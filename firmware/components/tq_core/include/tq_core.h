#pragma once
#include <stdbool.h>
#include <stdint.h>

#define TQ_PROTOCOL_VERSION 1u
#define TQ_THEME_COUNT 6u
#define TQ_LCD_NATIVE_WIDTH 172u
#define TQ_LCD_NATIVE_HEIGHT 640u
#define TQ_LCD_LANDSCAPE_WIDTH 640u
#define TQ_LCD_LANDSCAPE_HEIGHT 172u

typedef enum {
    TQ_EXPLORER=0, TQ_PIRATE, TQ_ADVENTURE, TQ_TACTICAL, TQ_CYBERPUNK, TQ_FANTASY
} tq_theme_t;
typedef enum { TQ_HOME=0,TQ_NAVIGATION,TQ_PUZZLE,TQ_REWARD,TQ_FINISHED } tq_screen_t;
typedef enum { TQ_BOARD_UNKNOWN=0,TQ_BOARD_V1=1,TQ_BOARD_V2=2 } tq_board_t;

typedef struct {
    uint8_t stage;
    tq_theme_t theme;
    tq_screen_t screen;
    bool connected;
    bool has_adventure;
} tq_state_t;

void tq_state_init(tq_state_t *state);
bool tq_set_theme(tq_state_t *state, unsigned theme);
bool tq_begin(tq_state_t *state);
bool tq_apply_progress(tq_state_t *state, unsigned stage);
bool tq_open_puzzle(tq_state_t *state);
bool tq_continue(tq_state_t *state);
unsigned tq_keys(const tq_state_t *state);
bool tq_board_ready_for_bsp(tq_board_t revision);
const char *tq_theme_name(unsigned theme);
