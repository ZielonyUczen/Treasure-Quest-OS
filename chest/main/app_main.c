#include "chest_core.h"
#include "esp_log.h"
#include "esp_random.h"
#include "esp_timer.h"
#include "mbedtls/md.h"
#include "mbedtls/platform_util.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include <string.h>

static const char *TAG="TQ_CHEST_SIM";
/* Self-test only: both signer and verifier are in this process. Never use this
 * key flow for a real lock. No network, GPIO, servo, motor or relay control. */
static bool sign_demo(const uint8_t key[32],const uint8_t nonce[16],uint8_t tag[32]){
 uint8_t message[32]={0};
 memcpy(message,"TQ-CHEST-P61",12);memcpy(message+16,nonce,16);
 const mbedtls_md_info_t *md=mbedtls_md_info_from_type(MBEDTLS_MD_SHA256);
 return md&&mbedtls_md_hmac(md,key,32,message,sizeof(message),tag)==0;
}
static bool verify_demo(const uint8_t key[32],const uint8_t nonce[16],const uint8_t tag[32]){
 uint8_t expected[32]={0};bool ok=sign_demo(key,nonce,expected);uint8_t diff=0;
 for(unsigned i=0;i<32;i++)diff|=expected[i]^tag[i];
 mbedtls_platform_zeroize(expected,sizeof(expected));return ok&&diff==0;
}
static uint64_t now_ms(void){return (uint64_t)(esp_timer_get_time()/1000);}
static bool scenario(void){
 chest_t c;chest_inputs_t i={.lid_closed=true,.link_alive=true};uint8_t key[32],nonce[16],tag[32];
 esp_fill_random(key,sizeof(key));esp_fill_random(nonce,sizeof(nonce));
 uint64_t t=now_ms();chest_init(&c,t);bool ok=chest_arm(&c,i,t)&&chest_challenge(&c,nonce,t)&&sign_demo(key,nonce,tag);
 if(ok){
  tag[0]^=1;ok=!verify_demo(key,nonce,tag)&&!chest_authorize(&c,nonce,false,i,t);tag[0]^=1;
  ok=ok&&verify_demo(key,nonce,tag)&&chest_authorize(&c,nonce,true,i,t);
  ok=ok&&!chest_authorize(&c,nonce,true,i,t);
  i.confirm=true;chest_step(&c,i,t+1);ok=ok&&c.phase==CHEST_OPENING&&c.sim_request;
  ESP_LOGI(TAG,"Virtual output only: %s",chest_phase_name(c.phase));
  i.lid_closed=false;i.lid_open=true;chest_step(&c,i,t+2);ok=ok&&c.phase==CHEST_OPEN&&!c.sim_request;
 }
 mbedtls_platform_zeroize(key,sizeof(key));mbedtls_platform_zeroize(tag,sizeof(tag));return ok;
}
void app_main(void){
 ESP_LOGW(TAG,"P6.1 ESP32-C3 SIMULATION ONLY - no physical output or network");
 bool ok=scenario();ESP_LOGI(TAG,"Controller + HMAC self-test: %s",ok?"PASS":"FAIL");
 for(;;){ESP_LOGI(TAG,"Safe idle; simulated actuator OFF");vTaskDelay(pdMS_TO_TICKS(10000));}
}
