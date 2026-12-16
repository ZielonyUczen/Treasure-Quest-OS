#include <assert.h>
#include <stdio.h>
#include "tq_ui_model.h"
int main(void){
 tq_snapshot_t s={.stage=2,.flags=TQ_COMP_PACK|TQ_COMP_GPS,.bearing=359};
 assert(tq_ui_keys(&s,true)==2);assert(tq_ui_keys(&s,false)==0);assert(tq_ui_gps(&s,true));assert(!tq_ui_gps(&s,false));
 assert(tq_ui_octant(359)==0);assert(tq_ui_octant(0)==0);assert(tq_ui_octant(22)==0);assert(tq_ui_octant(23)==1);assert(tq_ui_octant(90)==2);assert(tq_ui_octant(180)==4);assert(tq_ui_octant(270)==6);assert(tq_ui_octant(337)==7);assert(tq_ui_octant(338)==0);
 s.stage=4;assert(tq_ui_keys(&s,true)==3);assert(!tq_ui_gps(&s,true));s.flags=TQ_COMP_GPS;assert(!tq_ui_gps(&s,true));assert(tq_ui_keys(&s,true)==0);assert(!tq_ui_gps(NULL,true));puts("UI model: 18 checks passed");return 0;
}
