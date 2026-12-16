#pragma once
#include "tq_protocol.h"
/* Display-only model: never authorizes unlocking or modifies snapshots. */
static inline unsigned tq_ui_keys(const tq_snapshot_t *s,bool fresh){
 return fresh&&s&&(s->flags&TQ_COMP_PACK)?(s->stage>3?3:s->stage):0;
}
static inline bool tq_ui_gps(const tq_snapshot_t *s,bool fresh){
 return fresh&&s&&(s->flags&(TQ_COMP_PACK|TQ_COMP_GPS))==(TQ_COMP_PACK|TQ_COMP_GPS)&&s->stage<4&&s->bearing<360;
}
static inline unsigned tq_ui_octant(unsigned bearing){return ((bearing%360+22u)/45u)%8u;}
