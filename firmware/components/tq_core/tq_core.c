#include "tq_core.h"

void tq_state_init(tq_state_t *s) {
    if(s) *s=(tq_state_t){.stage=0,.theme=TQ_EXPLORER,.screen=TQ_HOME};
}
bool tq_set_theme(tq_state_t *s,unsigned theme) {
    if(!s || theme>=TQ_THEME_COUNT) return false;
    s->theme=(tq_theme_t)theme; return true;
}
bool tq_begin(tq_state_t *s) {
    if(!s || !s->has_adventure || s->stage>=4) return false;
    s->screen=TQ_NAVIGATION; return true;
}
bool tq_apply_progress(tq_state_t *s,unsigned stage) {
    if(!s || !s->has_adventure || stage>4 || stage<s->stage) return false;
    if(stage==s->stage) return true;
    s->stage=(uint8_t)stage;
    s->screen=stage==4?TQ_FINISHED:TQ_REWARD;
    return true;
}
bool tq_open_puzzle(tq_state_t *s) {
    if(!s || !s->has_adventure || s->screen!=TQ_NAVIGATION || s->stage>=4) return false;
    s->screen=TQ_PUZZLE; return true;
}
bool tq_continue(tq_state_t *s) {
    if(!s || s->screen!=TQ_REWARD || s->stage>=4) return false;
    s->screen=TQ_NAVIGATION;return true;
}
unsigned tq_keys(const tq_state_t *s) {return s?(s->stage>3?3:s->stage):0;}
bool tq_board_ready_for_bsp(tq_board_t revision) {return revision==TQ_BOARD_V1 || revision==TQ_BOARD_V2;}
const char *tq_theme_name(unsigned theme) {
    static const char *names[]={"Explorer","Pirate","Adventure","Tactical","Cyberpunk","Fantasy"};
    return theme<TQ_THEME_COUNT?names[theme]:"Unknown";
}
