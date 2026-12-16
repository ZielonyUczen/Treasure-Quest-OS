idf_component_register(SRCS "tq_link.c" "tq_ui.c" INCLUDE_DIRS "include" REQUIRES tq_core esp_wifi esp_event esp_netif esp_timer mbedtls lwip esp_hw_support heap freertos)
