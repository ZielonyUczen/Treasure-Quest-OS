idf_component_register(SRCS "app_main.c" INCLUDE_DIRS "." REQUIRES tq_core tq_display nvs_flash esp_psram esp_hw_support esp_system spi_flash heap freertos)
