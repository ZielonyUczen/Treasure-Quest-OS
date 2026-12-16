#include <assert.h>
#include <stdio.h>
#include "tq_protocol.h"
int main(void){
 uint8_t n[16]={0},p[32]={0};tq_snapshot_t s;
 p[16]=4;p[17]=5;p[18]=10;p[23]=123;p[26]=1;p[27]=14;
 assert(tq_decode(p,32,n,&s)&&s.stage==4&&s.distance==123&&s.bearing==270);
 assert(!tq_decode(p,31,n,&s));p[0]=1;assert(!tq_decode(p,32,n,&s));p[0]=0;
 assert(tq_chest_update(TQ_CHEST_LOCKED,&s,true,false)==TQ_CHEST_READY);
 assert(tq_chest_update(TQ_CHEST_READY,&s,true,true)==TQ_CHEST_OPEN);
 assert(tq_chest_update(TQ_CHEST_OPEN,&s,false,true)==TQ_CHEST_LOCKED);
 s.stage=3;assert(tq_chest_update(TQ_CHEST_LOCKED,&s,true,true)==TQ_CHEST_LOCKED);
 p[16]=3;assert(!tq_decode(p,32,n,&s));
 puts("PASS: companion decode, stale session and virtual chest interlock");
}
