idf_component_register(SRCS "tq_display.c" INCLUDE_DIRS "include" REQUIRES tq_core tq_companion esp_driver_gpio esp_driver_i2c esp_driver_ledc esp_driver_spi esp_lcd esp_timer heap freertos)
