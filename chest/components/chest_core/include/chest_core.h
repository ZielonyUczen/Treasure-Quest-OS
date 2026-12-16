#pragma once
#include <stdbool.h>
#include <stdint.h>
#include <stddef.h>
#define CHEST_NONCE_BYTES 16
#define CHEST_AUTH_MS 10000u
#define CHEST_SIM_OPEN_MS 1500u
typedef enum {CHEST_IDLE,CHEST_LOCKED,CHEST_AUTHORIZED,CHEST_OPENING,CHEST_OPEN,CHEST_FAULT} chest_phase_t;
typedef struct {
 bool lid_closed,lid_open,confirm,manual_release,obstruction,link_alive;
} chest_inputs_t;
typedef struct {
 chest_phase_t phase;
 uint64_t deadline,last_ms,challenge_at;
 uint8_t nonce[CHEST_NONCE_BYTES];
 bool challenge_valid,prev_confirm,sim_request;
} chest_t;
/* This core only models a virtual actuator; never wire sim_request to a GPIO. */
void chest_init(chest_t *c,uint64_t now);
bool chest_arm(chest_t *c,chest_inputs_t in,uint64_t now);
bool chest_challenge(chest_t *c,const uint8_t nonce[16],uint64_t now);
/* verified must come from independent signature verification, not a game stage. */
bool chest_authorize(chest_t *c,const uint8_t nonce[16],bool verified,chest_inputs_t in,uint64_t now);
void chest_step(chest_t *c,chest_inputs_t in,uint64_t now);
const char *chest_phase_name(chest_phase_t phase);
