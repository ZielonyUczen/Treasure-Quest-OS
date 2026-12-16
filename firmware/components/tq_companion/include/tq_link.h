#pragma once
#include "esp_err.h"
#include "tq_protocol.h"
esp_err_t tq_link_start(const char *ssid,const char *password,const char *code);
bool tq_link_snapshot(tq_snapshot_t *out);
const char *tq_link_status(void);
