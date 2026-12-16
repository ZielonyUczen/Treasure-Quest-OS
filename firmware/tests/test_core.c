#include <assert.h>
#include <stdio.h>
#include <string.h>
#include "tq_core.h"
int main(void) {
    tq_state_t s; tq_state_init(&s);
    assert(s.screen==TQ_HOME && !s.connected && !s.has_adventure);
    assert(!tq_begin(&s));assert(!tq_apply_progress(&s,1));
    assert(!tq_set_theme(&s,6));
    for(unsigned i=0;i<6;i++) { assert(tq_set_theme(&s,i));assert(s.theme==(tq_theme_t)i);assert(strcmp(tq_theme_name(i),"Unknown")!=0); }
    assert(strcmp(tq_theme_name(6),"Unknown")==0);
    s.has_adventure=true;assert(tq_begin(&s));assert(s.screen==TQ_NAVIGATION);
    assert(tq_open_puzzle(&s));assert(!tq_open_puzzle(&s));
    assert(tq_apply_progress(&s,1));assert(s.screen==TQ_REWARD && tq_keys(&s)==1);
    assert(tq_continue(&s));assert(tq_apply_progress(&s,3));assert(tq_keys(&s)==3);
    assert(!tq_apply_progress(&s,2));assert(!tq_apply_progress(&s,5));
    assert(tq_apply_progress(&s,4));assert(s.screen==TQ_FINISHED && tq_keys(&s)==3);
    assert(!tq_continue(&s));assert(!tq_begin(&s));assert(tq_apply_progress(&s,4));
    assert(!tq_board_ready_for_bsp(TQ_BOARD_UNKNOWN));assert(tq_board_ready_for_bsp(TQ_BOARD_V1));assert(tq_board_ready_for_bsp(TQ_BOARD_V2));
    assert(!tq_board_ready_for_bsp((tq_board_t)99));assert(TQ_LCD_LANDSCAPE_WIDTH==640 && TQ_LCD_LANDSCAPE_HEIGHT==172);
    puts("PASS: core state, themes, board profile");return 0;
}
