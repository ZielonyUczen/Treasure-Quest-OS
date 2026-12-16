#include <inttypes.h>
#include "esp_chip_info.h"
#include "esp_flash.h"
#include "esp_heap_caps.h"
#include "esp_log.h"
#include "esp_psram.h"
#include "esp_system.h"
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "nvs_flash.h"
#include "nvs.h"
#include "tq_core.h"
#include "tq_display.h"
#include "sdkconfig.h"

static const char *TAG="TQ_BOOT";
static tq_state_t state;

static void load_preferences(void) {
    esp_err_t err=nvs_flash_init();
    if(err!=ESP_OK) {
        ESP_LOGW(TAG,"NVS unavailable (%s); no erase performed",esp_err_to_name(err));
        return;
    }
    nvs_handle_t handle;
    if(nvs_open("tq",NVS_READONLY,&handle)==ESP_OK) {
        uint8_t theme=0;
        if(nvs_get_u8(handle,"theme",&theme)==ESP_OK) (void)tq_set_theme(&state,theme);
        nvs_close(handle);
    }
}
void app_main(void) {
    tq_state_init(&state);
    load_preferences();
    esp_chip_info_t chip;
    esp_chip_info(&chip);
    uint32_t flash=0;
    esp_err_t flash_status=esp_flash_get_size(NULL,&flash);
    size_t psram=esp_psram_is_initialized()?esp_psram_get_size():0;
    ESP_LOGI(TAG,"Treasure Quest Embedded OS P6 alpha | protocol=%u",TQ_PROTOCOL_VERSION);
    ESP_LOGI(TAG,"CPU cores=%u revision=%u reset_reason=%d",(unsigned)chip.cores,(unsigned)chip.revision,(int)esp_reset_reason());
    ESP_LOGI(TAG,"Flash=%" PRIu32 " bytes (%s), PSRAM=%zu bytes",flash,esp_err_to_name(flash_status),psram);
    ESP_LOGI(TAG,"Display target=%ux%u, theme=%s",TQ_LCD_LANDSCAPE_WIDTH,TQ_LCD_LANDSCAPE_HEIGHT,tq_theme_name(state.theme));
    tq_board_t board=TQ_BOARD_UNKNOWN;
#if CONFIG_TQ_BOARD_V1
    board=TQ_BOARD_V1;
#elif CONFIG_TQ_BOARD_V2
    board=TQ_BOARD_V2;
#endif
    if(board==TQ_BOARD_UNKNOWN)ESP_LOGW(TAG,"Board UNKNOWN: no display GPIO initialized.");
    else if(flash_status==ESP_OK && flash>=16u*1024u*1024u && psram>=8u*1024u*1024u){
        esp_err_t status=tq_display_run(board);
        ESP_LOGE(TAG,"Display stopped: %s; reboot or review revision",esp_err_to_name(status));
    }
    if(flash_status!=ESP_OK || flash<16u*1024u*1024u || psram<8u*1024u*1024u)
        ESP_LOGW(TAG,"Memory capacity differs from board profile; inspect hardware and sdkconfig.");
    for(;;) {
        ESP_LOGI(TAG,"HEARTBEAT stage=%u internal_free=%zu psram_free=%zu",(unsigned)state.stage,
            heap_caps_get_free_size(MALLOC_CAP_INTERNAL|MALLOC_CAP_8BIT),heap_caps_get_free_size(MALLOC_CAP_SPIRAM));
        vTaskDelay(pdMS_TO_TICKS(10000));
    }
}
