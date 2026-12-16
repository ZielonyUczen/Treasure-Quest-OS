#pragma once
#include <stdbool.h>
#include <stdint.h>
#include <stddef.h>
#include <string.h>
#define TQ_COMP_GPS 1u
#define TQ_COMP_PACK 2u
#define TQ_COMP_UNLOCKED 4u
#define TQ_COMP_FINAL 8u
typedef struct {uint8_t stage,theme,flags;uint32_t distance,bearing,sequence;} tq_snapshot_t;
static inline uint32_t tq_u32(const uint8_t *p){return (uint32_t)p[0]<<24|(uint32_t)p[1]<<16|(uint32_t)p[2]<<8|p[3];}
static inline bool tq_decode(const uint8_t *body,size_t n,const uint8_t nonce[16],tq_snapshot_t *out){
 if(!body||!nonce||!out||n!=32||memcmp(body,nonce,16)!=0||body[16]>4||body[17]>5||body[18]>15||body[19]!=0)return false;
 tq_snapshot_t s={.stage=body[16],.theme=body[17],.flags=body[18],.distance=tq_u32(body+20),.bearing=tq_u32(body+24),.sequence=tq_u32(body+28)};
 if(s.bearing>=360||s.distance>10000000||((s.flags&TQ_COMP_FINAL)!=0&&(!(s.flags&TQ_COMP_PACK)||s.stage!=4)))return false;
 *out=s;return true;
}
/* Virtual chest only. No GPIO or physical actuator. */
typedef enum {TQ_CHEST_LOCKED,TQ_CHEST_READY,TQ_CHEST_OPEN} tq_chest_t;
static inline tq_chest_t tq_chest_update(tq_chest_t old,const tq_snapshot_t *s,bool fresh,bool press){
 if(!fresh||!s||s->stage!=4||(s->flags&(TQ_COMP_FINAL|TQ_COMP_PACK))!=(TQ_COMP_FINAL|TQ_COMP_PACK))return TQ_CHEST_LOCKED;
 return old==TQ_CHEST_OPEN||press?TQ_CHEST_OPEN:TQ_CHEST_READY;
}
