#include "chest_core.h"
#include <assert.h>
#include <stdio.h>
static const uint8_t nonce[16]={1,2,3},wrong[16]={9};
static chest_inputs_t safe(void){return (chest_inputs_t){.lid_closed=true,.link_alive=true};}
static void prepare(chest_t *c,chest_inputs_t i){chest_init(c,0);assert(c->phase==CHEST_IDLE&&!c->sim_request);assert(chest_arm(c,i,1));assert(chest_challenge(c,nonce,2));}
static void authorize(chest_t *c,chest_inputs_t i){prepare(c,i);assert(chest_authorize(c,nonce,true,i,3));assert(c->phase==CHEST_AUTHORIZED&&!c->sim_request);}
int main(void){
 chest_t c;chest_inputs_t i=safe();prepare(&c,i);
 assert(!chest_authorize(&c,wrong,true,i,3));assert(!chest_authorize(&c,nonce,false,i,4));assert(chest_authorize(&c,nonce,true,i,5));assert(!chest_authorize(&c,nonce,true,i,6));
 chest_step(&c,i,7);assert(!c.sim_request);i.confirm=true;chest_step(&c,i,8);assert(c.phase==CHEST_OPENING&&c.sim_request);
 i.lid_closed=false;i.lid_open=true;chest_step(&c,i,9);assert(c.phase==CHEST_OPEN&&!c.sim_request);i=safe();chest_step(&c,i,10);assert(c.phase==CHEST_IDLE);
 prepare(&c,i);assert(!chest_authorize(&c,nonce,true,i,10002));assert(!c.challenge_valid);
 authorize(&c,i);chest_step(&c,i,10003);assert(c.phase==CHEST_IDLE&&!c.sim_request);
 authorize(&c,i);i.link_alive=false;chest_step(&c,i,4);assert(c.phase==CHEST_IDLE&&!c.sim_request);
 i=safe();authorize(&c,i);i.confirm=true;chest_step(&c,i,4);chest_step(&c,i,1504);assert(c.phase==CHEST_FAULT&&!c.sim_request);
 i=safe();authorize(&c,i);i.confirm=true;chest_step(&c,i,4);i.obstruction=true;chest_step(&c,i,5);assert(c.phase==CHEST_FAULT&&!c.sim_request);
 i=safe();authorize(&c,i);i.confirm=true;chest_step(&c,i,4);i.link_alive=false;chest_step(&c,i,5);assert(c.phase==CHEST_FAULT&&!c.sim_request);
 i=safe();authorize(&c,i);i.manual_release=true;chest_step(&c,i,4);assert(c.phase==CHEST_IDLE&&!c.sim_request);
 i=safe();authorize(&c,i);i.lid_open=true;chest_step(&c,i,4);assert(c.phase==CHEST_FAULT&&!c.sim_request);
 i=safe();authorize(&c,i);chest_step(&c,i,2);assert(c.phase==CHEST_FAULT&&!c.sim_request);
 authorize(&c,i);chest_init(&c,0);assert(c.phase==CHEST_IDLE&&!c.sim_request&&!c.challenge_valid);assert(!chest_authorize(&c,nonce,true,i,1));
 prepare(&c,i);i.confirm=true;assert(!chest_authorize(&c,nonce,true,i,3));assert(!c.sim_request);
 puts("PASS: challenge, expiry, replay, manual confirmation, timeout, obstruction, loss, reset");
}
