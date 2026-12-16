#include "tq_display.h"
#include "tq_geometry.h"
#include "tq_ui.h"
#include "sdkconfig.h"
#include <stdint.h>
#include <stdio.h>
#include "driver/gpio.h"
#include "driver/i2c_master.h"
#include "driver/ledc.h"
#include "driver/spi_master.h"
#include "esp_lcd_panel_io.h"
#include "esp_lcd_panel_ops.h"
#include "esp_lcd_panel_vendor.h"
#include "esp_lcd_axs15231b.h"
#include "esp_io_expander_tca9554.h"
#include "esp_heap_caps.h"
#include "esp_log.h"
#include "esp_timer.h"
#include "freertos/FreeRTOS.h"
#include "freertos/semphr.h"
#include "freertos/task.h"
#include "lvgl.h"

static const char *TAG="TQ_LCD";
static i2c_master_bus_handle_t touch_bus,sys_bus;
static i2c_master_dev_handle_t touch_dev;
static esp_io_expander_handle_t expander;
static esp_lcd_panel_handle_t panel;
static SemaphoreHandle_t dma_done;
static uint16_t *frame,*dma;
static bool display_fault;
static lv_obj_t *counter;
static unsigned taps;
static bool v2;

#define BL_ENABLE (1ULL<<1)
#define LCD_RESET (1ULL<<5)
#define TOUCH_INT (1ULL<<0)

static esp_err_t i2c_start(int port,gpio_num_t sda,gpio_num_t scl,i2c_master_bus_handle_t *bus){
    i2c_master_bus_config_t c={.i2c_port=port,.sda_io_num=sda,.scl_io_num=scl,.clk_source=I2C_CLK_SRC_DEFAULT,.glitch_ignore_cnt=7,.flags.enable_internal_pullup=true};
    return i2c_new_master_bus(&c,bus);
}
static esp_err_t backlight(unsigned duty){
    esp_err_t e=ledc_set_duty(LEDC_LOW_SPEED_MODE,LEDC_CHANNEL_1,duty);
    if(e!=ESP_OK)return e;
    return ledc_update_duty(LEDC_LOW_SPEED_MODE,LEDC_CHANNEL_1);
}
#define TRY(call) do {esp_err_t err=(call);if(err!=ESP_OK){ESP_LOGE(TAG,"%s: %s",#call,esp_err_to_name(err));return err;}}while(0)
static esp_err_t pins_setup(void){
    if(v2){
        TRY(i2c_start(I2C_NUM_0,GPIO_NUM_47,GPIO_NUM_48,&sys_bus));
        TRY(esp_io_expander_new_i2c_tca9554(sys_bus,ESP_IO_EXPANDER_I2C_TCA9554_ADDRESS_000,&expander));
        TRY(esp_io_expander_set_dir(expander,TOUCH_INT,IO_EXPANDER_INPUT));
        TRY(esp_io_expander_set_dir(expander,BL_ENABLE|LCD_RESET,IO_EXPANDER_OUTPUT));
        TRY(esp_io_expander_set_level(expander,BL_ENABLE,0));
        TRY(esp_io_expander_set_level(expander,LCD_RESET,1));
    }else{
        TRY(gpio_set_direction(GPIO_NUM_21,GPIO_MODE_OUTPUT));TRY(gpio_set_level(GPIO_NUM_21,1));
    }
    ledc_timer_config_t timer={.speed_mode=LEDC_LOW_SPEED_MODE,.duty_resolution=LEDC_TIMER_8_BIT,.timer_num=LEDC_TIMER_3,.freq_hz=50000,.clk_cfg=LEDC_AUTO_CLK};
    ledc_channel_config_t channel={.gpio_num=v2?GPIO_NUM_42:GPIO_NUM_8,.speed_mode=LEDC_LOW_SPEED_MODE,.channel=LEDC_CHANNEL_1,.intr_type=LEDC_INTR_DISABLE,.timer_sel=LEDC_TIMER_3,.duty=0,.hpoint=0};
    TRY(ledc_timer_config(&timer));TRY(ledc_channel_config(&channel));
    TRY(i2c_start(I2C_NUM_1,GPIO_NUM_17,GPIO_NUM_18,&touch_bus));
    i2c_device_config_t tc={.dev_addr_length=I2C_ADDR_BIT_LEN_7,.device_address=0x3b,.scl_speed_hz=300000};
    TRY(i2c_master_bus_add_device(touch_bus,&tc,&touch_dev));
    return ESP_OK;
}
static esp_err_t reset_level(int value){
    return v2?esp_io_expander_set_level(expander,LCD_RESET,value):gpio_set_level(GPIO_NUM_21,value);
}
static bool transfer_done(esp_lcd_panel_io_handle_t io,esp_lcd_panel_io_event_data_t *event,void *ctx){
    (void)io;(void)event;(void)ctx;BaseType_t wake=pdFALSE;xSemaphoreGiveFromISR(dma_done,&wake);return wake==pdTRUE;
}
static esp_err_t panel_setup(void){
    spi_bus_config_t bus={.sclk_io_num=10,.data0_io_num=11,.data1_io_num=12,.data2_io_num=13,.data3_io_num=14,.max_transfer_sz=TQ_NATIVE_W*TQ_DMA_ROWS*2};
    TRY(spi_bus_initialize(SPI3_HOST,&bus,SPI_DMA_CH_AUTO));
    esp_lcd_panel_io_spi_config_t io={.cs_gpio_num=9,.dc_gpio_num=-1,.spi_mode=3,.pclk_hz=40000000,.trans_queue_depth=1,.on_color_trans_done=transfer_done,.lcd_cmd_bits=32,.lcd_param_bits=8,.flags.quad_mode=true};
    esp_lcd_panel_io_handle_t panel_io;
    TRY(esp_lcd_new_panel_io_spi((esp_lcd_spi_bus_handle_t)SPI3_HOST,&io,&panel_io));
    static const axs15231b_lcd_init_cmd_t init_cmds[]={{0x11,NULL,0,100},{0x29,NULL,0,100}};
    axs15231b_vendor_config_t vendor={.init_cmds=init_cmds,.init_cmds_size=sizeof(init_cmds)/sizeof(init_cmds[0]),.flags.use_qspi_interface=1};
    esp_lcd_panel_dev_config_t config={.reset_gpio_num=-1,.rgb_ele_order=LCD_RGB_ELEMENT_ORDER_RGB,.bits_per_pixel=16,.vendor_config=&vendor};
    TRY(esp_lcd_new_panel_axs15231b(panel_io,&config,&panel));
    TRY(reset_level(1));vTaskDelay(pdMS_TO_TICKS(30));TRY(reset_level(0));vTaskDelay(pdMS_TO_TICKS(250));TRY(reset_level(1));vTaskDelay(pdMS_TO_TICKS(30));
    TRY(esp_lcd_panel_init(panel));return ESP_OK;
}
static void flush(lv_display_t *d,const lv_area_t *area,uint8_t *pixels){
    if(display_fault){lv_display_flush_ready(d);return;}
    if(area->x1!=0||area->y1!=0||area->x2!=TQ_LOGICAL_W-1||area->y2!=TQ_LOGICAL_H-1){display_fault=true;ESP_LOGE(TAG,"Expected full frame");lv_display_flush_ready(d);return;}
    const uint16_t *src=(const uint16_t *)pixels;
    for(unsigned y=0;y<TQ_NATIVE_H;y+=TQ_DMA_ROWS){
        unsigned rows=TQ_NATIVE_H-y<TQ_DMA_ROWS?TQ_NATIVE_H-y:TQ_DMA_ROWS;
        for(unsigned j=0;j<rows;j++)for(unsigned x=0;x<TQ_NATIVE_W;x++)
            dma[j*TQ_NATIVE_W+x]=tq_rgb565_wire(src[tq_landscape_index(x,y+j)]);
        (void)xSemaphoreTake(dma_done,0);
        esp_err_t e=esp_lcd_panel_draw_bitmap(panel,0,(int)y,TQ_NATIVE_W,(int)(y+rows),dma);
        if(e!=ESP_OK||xSemaphoreTake(dma_done,pdMS_TO_TICKS(1000))!=pdTRUE){
            display_fault=true;ESP_LOGE(TAG,"Transfer failed or timed out; no DMA buffer reuse");break;
        }
    }
    lv_display_flush_ready(d);
}
static void read_touch(lv_indev_t *dev,lv_indev_data_t *data){
    (void)dev;
    static const uint8_t cmd[]={0xb5,0xab,0xa5,0x5a,0,0,0,0x0e,0,0,0};
    uint8_t b[32]={0};data->state=LV_INDEV_STATE_RELEASED;
    if(i2c_master_transmit_receive(touch_dev,cmd,sizeof(cmd),b,sizeof(b),30)!=ESP_OK||b[1]==0||b[1]>=5)return;
    unsigned rawx=((unsigned)(b[2]&0xf)<<8)|b[3],rawy=((unsigned)(b[4]&0xf)<<8)|b[5];
    tq_xy_t p;if(!tq_touch_landscape(rawx,rawy,&p))return;
    data->point.x=p.x;data->point.y=p.y;data->state=LV_INDEV_STATE_PRESSED;
}
static uint32_t tick_ms(void){return (uint32_t)(esp_timer_get_time()/1000);}
static void tap(lv_event_t *event){
    const char *name=lv_event_get_user_data(event);taps++;lv_label_set_text_fmt(counter,"Touch %s | taps: %u",name,taps);ESP_LOGI(TAG,"Touch %s (%u)",name,taps);
}
static void __attribute__((unused)) ui_create(void){
    lv_obj_t *screen=lv_screen_active();lv_obj_remove_style_all(screen);lv_obj_set_style_bg_color(screen,lv_color_hex(0x10261e),0);lv_obj_set_style_bg_opa(screen,LV_OPA_COVER,0);
    lv_obj_t *title=lv_label_create(screen);lv_label_set_text(title,v2?"TREASURE QUEST OS | P5.2 | V2":"TREASURE QUEST OS | P5.2 | V1");lv_obj_set_style_text_color(title,lv_color_hex(0x98e8aa),0);lv_obj_set_style_text_font(title,&lv_font_montserrat_16,0);lv_obj_align(title,LV_ALIGN_TOP_MID,0,9);
    counter=lv_label_create(screen);lv_label_set_text(counter,"Touch test | 640 x 172 | RGB565");lv_obj_set_style_text_color(counter,lv_color_hex(0xffffff),0);lv_obj_align(counter,LV_ALIGN_TOP_MID,0,33);
    static const char *names[]={"LEFT / RED","CENTER / GREEN","RIGHT / BLUE"};
    static const uint32_t colors[]={0xa82020,0x206a31,0x2152a3};
    for(int i=0;i<3;i++){
        lv_obj_t *button=lv_button_create(screen);lv_obj_set_size(button,196,86);lv_obj_set_pos(button,16+i*206,67);lv_obj_set_style_bg_color(button,lv_color_hex(colors[i]),0);lv_obj_add_event_cb(button,tap,LV_EVENT_CLICKED,(void *)names[i]);
        lv_obj_t *label=lv_label_create(button);lv_label_set_text(label,names[i]);lv_obj_set_style_text_color(label,lv_color_hex(0xffffff),0);lv_obj_center(label);
    }
}
esp_err_t tq_display_run(tq_board_t revision){
    if(!tq_board_ready_for_bsp(revision))return ESP_ERR_INVALID_ARG;
    v2=revision==TQ_BOARD_V2;
    dma_done=xSemaphoreCreateBinary();frame=heap_caps_malloc(TQ_FRAME_BYTES,MALLOC_CAP_SPIRAM|MALLOC_CAP_8BIT);dma=heap_caps_malloc(TQ_NATIVE_W*TQ_DMA_ROWS*2,MALLOC_CAP_INTERNAL|MALLOC_CAP_DMA);
    if(!dma_done||!frame||!dma)return ESP_ERR_NO_MEM;
    TRY(pins_setup());TRY(panel_setup());
    lv_init();lv_tick_set_cb(tick_ms);lv_display_t *d=lv_display_create(TQ_LOGICAL_W,TQ_LOGICAL_H);
    if(!d)return ESP_ERR_NO_MEM;
    lv_display_set_color_format(d,LV_COLOR_FORMAT_RGB565);lv_display_set_buffers(d,frame,NULL,TQ_FRAME_BYTES,LV_DISPLAY_RENDER_MODE_FULL);lv_display_set_flush_cb(d,flush);
    lv_indev_t *input=lv_indev_create();if(!input)return ESP_ERR_NO_MEM;
    lv_indev_set_type(input,LV_INDEV_TYPE_POINTER);lv_indev_set_display(input,d);lv_indev_set_read_cb(input,read_touch);
    tq_ui_start();lv_refr_now(d);
    if(display_fault)return ESP_FAIL;
    TRY(backlight(160));if(v2)TRY(esp_io_expander_set_level(expander,BL_ENABLE,1));
    ESP_LOGI(TAG,"P5.2 LCD ready (V%d), test touch corners; 220160 B PSRAM, 22016 B DMA",(int)revision);
    while(!display_fault){uint32_t delay=lv_timer_handler();if(delay<10)delay=10;if(delay>30)delay=30;vTaskDelay(pdMS_TO_TICKS(delay));}
    (void)backlight(0);if(v2)(void)esp_io_expander_set_level(expander,BL_ENABLE,0);return ESP_FAIL;
}
