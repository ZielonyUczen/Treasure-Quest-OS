#include "chest_core.h"
#include <string.h>
static bool sane(chest_inputs_t i){return !(i.lid_closed&&i.lid_open)&&!i.obstruction;}
static bool closed_ok(chest_inputs_t i){return sane(i)&&i.lid_closed&&!i.lid_open&&i.link_alive&&!i.manual_release;}
static void invalidate(chest_t *c){c->challenge_valid=false;memset(c->nonce,0,sizeof(c->nonce));}
static void enter(chest_t *c,chest_phase_t p){c->phase=p;c->deadline=0;c->sim_request=false;invalidate(c);}
static bool time_ok(chest_t *c,uint64_t now){if(now<c->last_ms||now>UINT64_MAX-CHEST_AUTH_MS){enter(c,CHEST_FAULT);return false;}c->last_ms=now;return true;}
void chest_init(chest_t *c,uint64_t now){if(c){memset(c,0,sizeof(*c));c->phase=CHEST_IDLE;c->last_ms=now;}}
bool chest_arm(chest_t *c,chest_inputs_t i,uint64_t now){
 if(!c||!time_ok(c,now)||c->phase!=CHEST_IDLE||!closed_ok(i)||i.confirm)return false;
 enter(c,CHEST_LOCKED);c->prev_confirm=false;return true;
}
bool chest_challenge(chest_t *c,const uint8_t nonce[16],uint64_t now){
 if(!c||!nonce||!time_ok(c,now)||c->phase!=CHEST_LOCKED)return false;
 uint8_t any=0;for(size_t i=0;i<16;i++)any|=nonce[i];if(!any)return false;
 memcpy(c->nonce,nonce,16);c->challenge_at=now;c->challenge_valid=true;return true;
}
bool chest_authorize(chest_t *c,const uint8_t nonce[16],bool verified,chest_inputs_t i,uint64_t now){
 if(!c||!nonce||!time_ok(c,now)||c->phase!=CHEST_LOCKED||!c->challenge_valid)return false;
 if(!closed_ok(i)||i.confirm||now-c->challenge_at>=CHEST_AUTH_MS){invalidate(c);return false;}
 uint8_t diff=0;for(size_t k=0;k<16;k++)diff|=nonce[k]^c->nonce[k];
 if(!verified||diff)return false;
 /* consume challenge before granting permission; a reset returns to IDLE. */
 enter(c,CHEST_AUTHORIZED);c->deadline=now+CHEST_AUTH_MS;c->prev_confirm=false;return true;
}
void chest_step(chest_t *c,chest_inputs_t i,uint64_t now){
 if(!c||!time_ok(c,now))return;
 bool rising=i.confirm&&!c->prev_confirm;c->prev_confirm=i.confirm;
 if(!sane(i)){enter(c,CHEST_FAULT);return;}
 if(i.manual_release){enter(c,CHEST_IDLE);return;}
 switch(c->phase){
 case CHEST_IDLE:case CHEST_FAULT: return;
 case CHEST_LOCKED:if(!closed_ok(i))enter(c,CHEST_IDLE);else if(c->challenge_valid&&now-c->challenge_at>=CHEST_AUTH_MS)invalidate(c);return;
 case CHEST_AUTHORIZED:
  if(!closed_ok(i)||now>=c->deadline){enter(c,CHEST_IDLE);return;}
  if(rising){enter(c,CHEST_OPENING);c->deadline=now+CHEST_SIM_OPEN_MS;c->sim_request=true;}return;
 case CHEST_OPENING:
  if(!i.link_alive){enter(c,CHEST_FAULT);return;}
  if(i.lid_open){enter(c,CHEST_OPEN);return;}
  if(now>=c->deadline){enter(c,CHEST_FAULT);return;}return;
 case CHEST_OPEN:if(i.lid_closed)enter(c,CHEST_IDLE);return;
 default:enter(c,CHEST_FAULT);return;
 }
}
const char *chest_phase_name(chest_phase_t p){
 switch(p){case CHEST_IDLE:return "IDLE";case CHEST_LOCKED:return "LOCKED";case CHEST_AUTHORIZED:return "AUTHORIZED";case CHEST_OPENING:return "SIM_OPENING";case CHEST_OPEN:return "OPEN";default:return "FAULT";}
}
