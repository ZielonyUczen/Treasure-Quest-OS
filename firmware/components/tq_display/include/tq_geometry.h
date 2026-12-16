#pragma once
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>
#define TQ_NATIVE_W 172
#define TQ_NATIVE_H 640
#define TQ_LOGICAL_W 640
#define TQ_LOGICAL_H 172
#define TQ_DMA_ROWS 64
#define TQ_FRAME_BYTES (TQ_NATIVE_W*TQ_NATIVE_H*2u)
typedef struct {int x,y;} tq_xy_t;
/* Based on the vendor portrait touch mapping: native x=raw_y, native y=639-raw_x.
 * Landscape display mapping: logical x=native y, logical y=171-native x. */
static inline bool tq_touch_landscape(unsigned raw_x,unsigned raw_y,tq_xy_t *out){
    if(!out||raw_x>=TQ_NATIVE_H||raw_y>=TQ_NATIVE_W)return false;
    out->x=TQ_NATIVE_H-1-(int)raw_x;out->y=TQ_NATIVE_W-1-(int)raw_y;return true;
}
static inline size_t tq_landscape_index(unsigned native_x,unsigned native_y){
    return (size_t)(TQ_NATIVE_W-1-native_x)*TQ_LOGICAL_W+native_y;
}
static inline uint16_t tq_rgb565_wire(uint16_t pixel){return (uint16_t)((pixel<<8)|(pixel>>8));}
