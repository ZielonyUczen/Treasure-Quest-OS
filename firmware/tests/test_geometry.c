#include <assert.h>
#include <stdio.h>
#include "tq_geometry.h"
int main(void){
    tq_xy_t p;
    assert(tq_touch_landscape(0,0,&p)&&p.x==639&&p.y==171);
    assert(tq_touch_landscape(639,171,&p)&&p.x==0&&p.y==0);
    assert(tq_touch_landscape(319,85,&p)&&p.x==320&&p.y==86);
    assert(!tq_touch_landscape(640,0,&p));assert(!tq_touch_landscape(0,172,&p));assert(!tq_touch_landscape(0,0,0));
    assert(tq_landscape_index(171,0)==0);assert(tq_landscape_index(0,639)==110079);
    for(unsigned y=0;y<TQ_NATIVE_H;y++)for(unsigned x=0;x<TQ_NATIVE_W;x++)assert(tq_landscape_index(x,y)<TQ_NATIVE_W*TQ_NATIVE_H);
    assert(tq_rgb565_wire(0xf800)==0x00f8);assert(TQ_FRAME_BYTES==220160);
    puts("PASS: orientation, bounds, RGB565");
}
