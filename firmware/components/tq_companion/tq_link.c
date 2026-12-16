#include "tq_link.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <errno.h>
#include <unistd.h>
#include <fcntl.h>
#include <stdatomic.h>
#include "esp_wifi.h"
#include "esp_event.h"
#include "esp_netif.h"
#include "esp_random.h"
#include "esp_timer.h"
#include "esp_log.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "lwip/sockets.h"
#include "lwip/inet.h"
#include "mbedtls/gcm.h"
#include "mbedtls/platform_util.h"

static uint8_t key[32];static struct sockaddr_in remote;
static portMUX_TYPE mux=portMUX_INITIALIZER_UNLOCKED;
static tq_snapshot_t snapshot;static int64_t received;
static atomic_bool started,has_ip;
static atomic_int status;
static int hexval(char c){return c>='0'&&c<='9'?c-'0':c>='a'&&c<='f'?c-'a'+10:c>='A'&&c<='F'?c-'A'+10:-1;}
static bool parse(const char *code){
 char ip[16],hex[65],extra;unsigned port;
 if(sscanf(code,"TQ5:%15[0-9.]:%u:%64[0-9a-fA-F]%c",ip,&port,hex,&extra)!=3||strlen(hex)!=64||port==0||port>65535)return false;
 struct in_addr a;if(inet_pton(AF_INET,ip,&a)!=1)return false;uint32_t h=ntohl(a.s_addr);
 if(!((h>>24)==10||(h>>20)==0xac1||(h>>16)==0xc0a8))return false;
 for(int i=0;i<32;i++){int x=hexval(hex[2*i]),y=hexval(hex[2*i+1]);if(x<0||y<0)return false;key[i]=(uint8_t)(x*16+y);}
 remote=(struct sockaddr_in){.sin_family=AF_INET,.sin_port=htons((uint16_t)port),.sin_addr=a};return true;
}
static void wifi_event(void *arg,esp_event_base_t base,int32_t id,void *data){
 (void)arg;(void)data;
 if(base==IP_EVENT&&id==IP_EVENT_STA_GOT_IP){atomic_store(&has_ip,true);atomic_store(&status,2);}
 else if(base==WIFI_EVENT&&id==WIFI_EVENT_STA_DISCONNECTED){atomic_store(&has_ip,false);atomic_store(&status,1);(void)esp_wifi_connect();}
}
static bool transfer(int fd,uint8_t *b,size_t n,bool sending){
 while(n){int r=sending?send(fd,b,n,0):recv(fd,b,n,0);if(r<=0)return false;b+=r;n-=(size_t)r;}return true;
}
static bool exchange(void){
 int fd=socket(AF_INET,SOCK_STREAM,IPPROTO_TCP);if(fd<0)return false;
 struct timeval tv={.tv_sec=2,.tv_usec=0};setsockopt(fd,SOL_SOCKET,SO_RCVTIMEO,&tv,sizeof(tv));setsockopt(fd,SOL_SOCKET,SO_SNDTIMEO,&tv,sizeof(tv));
 bool ok=false;uint8_t nonce[16],req[48],reply[64],plain[32],aad=3;mbedtls_gcm_context g;mbedtls_gcm_init(&g);
 int old=fcntl(fd,F_GETFL,0);if(old<0||fcntl(fd,F_SETFL,old|O_NONBLOCK)<0)goto done;
 int result=connect(fd,(struct sockaddr *)&remote,sizeof(remote));
 if(result!=0){if(errno!=EINPROGRESS)goto done;fd_set set;FD_ZERO(&set);FD_SET(fd,&set);struct timeval timeout={.tv_sec=2,.tv_usec=0};if(select(fd+1,NULL,&set,NULL,&timeout)<=0)goto done;int error=0;socklen_t len=sizeof(error);if(getsockopt(fd,SOL_SOCKET,SO_ERROR,&error,&len)!=0||error!=0)goto done;}
 if(fcntl(fd,F_SETFL,old)<0)goto done;
 if(mbedtls_gcm_setkey(&g,MBEDTLS_CIPHER_ID_AES,key,256)!=0)goto done;
 esp_fill_random(nonce,sizeof(nonce));esp_fill_random(req+4,12);req[0]=req[1]=req[2]=0;req[3]=44;
 if(mbedtls_gcm_crypt_and_tag(&g,MBEDTLS_GCM_ENCRYPT,16,req+4,12,&aad,1,nonce,req+16,16,req+32)!=0)goto done;
 if(!transfer(fd,req,sizeof(req),true)||!transfer(fd,reply,4,false)||tq_u32(reply)!=60||!transfer(fd,reply+4,60,false))goto done;
 aad=4;if(mbedtls_gcm_auth_decrypt(&g,32,reply+4,12,&aad,1,reply+48,16,reply+16,plain)!=0)goto done;
 tq_snapshot_t s;if(!tq_decode(plain,sizeof(plain),nonce,&s))goto done;
 portENTER_CRITICAL(&mux);snapshot=s;received=esp_timer_get_time();portEXIT_CRITICAL(&mux);ok=true;
 done:mbedtls_gcm_free(&g);close(fd);return ok;
}
static void poll_task(void *arg){(void)arg;for(;;){if(atomic_load(&has_ip))atomic_store(&status,exchange()?3:2);vTaskDelay(pdMS_TO_TICKS(1000));}}
#define CHECK(x) do{esp_err_t e=(x);if(e!=ESP_OK){atomic_store(&status,4);return e;}}while(0)
esp_err_t tq_link_start(const char *ssid,const char *password,const char *code){
 if(atomic_load(&started))return ESP_ERR_INVALID_STATE;
 if(!ssid||!password||!code||strlen(ssid)<1||strlen(ssid)>32||strlen(password)<8||strlen(password)>63||!parse(code))return ESP_ERR_INVALID_ARG;
 atomic_store(&started,true);atomic_store(&status,1);
 CHECK(esp_netif_init());esp_err_t e=esp_event_loop_create_default();if(e!=ESP_OK&&e!=ESP_ERR_INVALID_STATE){atomic_store(&status,4);return e;}
 if(!esp_netif_create_default_wifi_sta()){atomic_store(&status,4);return ESP_ERR_NO_MEM;}
 wifi_init_config_t init=WIFI_INIT_CONFIG_DEFAULT();CHECK(esp_wifi_init(&init));CHECK(esp_wifi_set_storage(WIFI_STORAGE_RAM));
 CHECK(esp_event_handler_register(WIFI_EVENT,WIFI_EVENT_STA_DISCONNECTED,wifi_event,NULL));CHECK(esp_event_handler_register(IP_EVENT,IP_EVENT_STA_GOT_IP,wifi_event,NULL));
 wifi_config_t c={0};memcpy(c.sta.ssid,ssid,strlen(ssid));memcpy(c.sta.password,password,strlen(password));c.sta.threshold.authmode=WIFI_AUTH_WPA2_PSK;
 CHECK(esp_wifi_set_mode(WIFI_MODE_STA));e=esp_wifi_set_config(WIFI_IF_STA,&c);mbedtls_platform_zeroize(&c,sizeof(c));CHECK(e);
 CHECK(esp_wifi_start());CHECK(esp_wifi_connect());
 if(xTaskCreate(poll_task,"tq_link",8192,NULL,3,NULL)!=pdPASS){atomic_store(&status,4);return ESP_ERR_NO_MEM;}return ESP_OK;
}
bool tq_link_snapshot(tq_snapshot_t *out){if(!out)return false;portENTER_CRITICAL(&mux);int64_t t=received;*out=snapshot;portEXIT_CRITICAL(&mux);return t>0&&atomic_load(&has_ip)&&esp_timer_get_time()-t<5000000;}
const char *tq_link_status(void){switch(atomic_load(&status)){case 1:return "Wi-Fi connecting";case 2:return "Waiting for Android";case 3:return "Linked";case 4:return "Setup error - reboot";default:return "Not paired";}}
