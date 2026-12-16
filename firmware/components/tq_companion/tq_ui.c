#include "tq_ui.h"
#include "tq_ui_model.h"
#include "tq_link.h"
#include "tq_core.h"
#include "esp_heap_caps.h"
#include "esp_timer.h"
#include "lvgl.h"
#include <stdio.h>
#include <string.h>
static lv_obj_t *screen,*heading,*info,*ssid,*pass,*code,*keyboard,*open_btn,*reward_bar,*compass_dot,*key_slot[3];
static unsigned theme,page,last_stage=255;static tq_chest_t chest;
static uint32_t bg[]={0x10261e,0x27180e,0x252213,0x101b20,0x1a1030,0x21162e};
static uint32_t surface[]={0x214438,0x4b3020,0x494223,0x25343c,0x31204b,0x402a50};
static uint32_t accent[]={0x98e8aa,0xffd18a,0xf5dc82,0xb5e5bb,0x79f7f5,0xddbcff};
static uint32_t gold[]={0xf0d477,0xffe1a5,0xffb95f,0xe6f4a1,0xff8ce4,0xffd58c};
static const char *directions[]={"N","NE","E","SE","S","SW","W","NW"};
static lv_obj_t *label(const char *s,int x,int y){lv_obj_t *l=lv_label_create(screen);lv_label_set_text(l,s);lv_obj_set_pos(l,x,y);lv_obj_set_style_text_color(l,lv_color_hex(0xfaf7f0),0);return l;}
static void render(unsigned next);
static void nav(lv_event_t *e){render((unsigned)(uintptr_t)lv_event_get_user_data(e));}
static lv_obj_t *button(const char *s,int x,int y,int w,int h,lv_event_cb_t cb,void *data){
 lv_obj_t *b=lv_button_create(screen);lv_obj_set_size(b,w,h);lv_obj_set_pos(b,x,y);lv_obj_set_style_bg_color(b,lv_color_hex(surface[theme]),0);lv_obj_set_style_border_width(b,1,0);lv_obj_set_style_border_color(b,lv_color_hex(accent[theme]),0);lv_obj_t *l=lv_label_create(b);lv_label_set_text(l,s);lv_obj_center(l);lv_obj_add_event_cb(b,cb,LV_EVENT_CLICKED,data);return b;
}
static lv_obj_t *card(int x,int y,int w,int h){
 lv_obj_t *o=lv_obj_create(screen);lv_obj_remove_style_all(o);lv_obj_remove_flag(o,LV_OBJ_FLAG_SCROLLABLE);
 lv_obj_set_pos(o,x,y);lv_obj_set_size(o,w,h);lv_obj_set_style_radius(o,12,0);lv_obj_set_style_bg_opa(o,LV_OPA_COVER,0);lv_obj_set_style_bg_color(o,lv_color_hex(surface[theme]),0);return o;
}
static void tile(const char *title,const char *sub,int x,int y,int w,unsigned dest){
 lv_obj_t *b=button(title,x,y,w,58,nav,(void *)(uintptr_t)dest);
 lv_obj_set_style_radius(b,12,0);lv_obj_set_style_border_width(b,0,0);
 lv_obj_t *heading_label=lv_obj_get_child(b,0);lv_obj_set_style_text_font(heading_label,&lv_font_montserrat_16,0);
 lv_obj_set_style_text_color(heading_label,lv_color_hex(accent[theme]),0);lv_obj_align(heading_label,LV_ALIGN_TOP_MID,0,3);
 lv_obj_t *s=lv_label_create(b);lv_label_set_text(s,sub);lv_obj_set_style_text_color(s,lv_color_hex(0xfaf7f0),0);lv_obj_align(s,LV_ALIGN_BOTTOM_MID,0,-2);
}
static void key_cards(void){
 for(int i=0;i<3;i++){int x=20+i*76;key_slot[i]=card(x,97,66,39);lv_obj_t *l=lv_label_create(key_slot[i]);lv_label_set_text_fmt(l,"KEY %d",i+1);lv_obj_center(l);}
}
static void compass(void){
 lv_obj_t *ring=card(25,40,124,124);lv_obj_set_style_radius(ring,LV_RADIUS_CIRCLE,0);
 lv_obj_set_style_border_width(ring,1,0);lv_obj_set_style_border_color(ring,lv_color_hex(accent[theme]),0);
 label("N",81,43);label("E",131,94);label("S",82,145);label("W",30,94);
 compass_dot=card(81,54,12,12);lv_obj_set_style_radius(compass_dot,LV_RADIUS_CIRCLE,0);lv_obj_set_style_bg_color(compass_dot,lv_color_hex(gold[theme]),0);lv_obj_add_flag(compass_dot,LV_OBJ_FLAG_HIDDEN);
}
static void change_theme(lv_event_t *e){(void)e;theme=(theme+1)%6;render(3);}
static void focus(lv_event_t *e){lv_obj_t *a=lv_event_get_target(e);lv_keyboard_set_textarea(keyboard,a);lv_obj_clear_flag(keyboard,LV_OBJ_FLAG_HIDDEN);}
static void hide_keyboard(lv_event_t *e){(void)e;lv_keyboard_set_textarea(keyboard,NULL);lv_obj_add_flag(keyboard,LV_OBJ_FLAG_HIDDEN);}
static lv_obj_t *field(const char *placeholder,int x,int y,int w,int max,bool secret){
 lv_obj_t *a=lv_textarea_create(screen);lv_obj_set_size(a,w,38);lv_obj_set_pos(a,x,y);lv_textarea_set_one_line(a,true);lv_textarea_set_max_length(a,max);lv_textarea_set_placeholder_text(a,placeholder);lv_textarea_set_password_mode(a,secret);lv_obj_add_event_cb(a,focus,LV_EVENT_CLICKED,NULL);return a;
}
static void connect_click(lv_event_t *e){(void)e;esp_err_t r=tq_link_start(lv_textarea_get_text(ssid),lv_textarea_get_text(pass),lv_textarea_get_text(code));if(r==ESP_OK){lv_textarea_set_text(pass,"");lv_textarea_set_text(code,"");render(0);}else lv_label_set_text(info,"Invalid setup / restart if already started");}
static void add_bar(int x,int y,int w,int max){reward_bar=lv_bar_create(screen);lv_obj_set_size(reward_bar,w,12);lv_obj_set_pos(reward_bar,x,y);lv_bar_set_range(reward_bar,0,max);lv_obj_set_style_bg_color(reward_bar,lv_color_hex(surface[theme]),LV_PART_MAIN);lv_obj_set_style_bg_color(reward_bar,lv_color_hex(accent[theme]),LV_PART_INDICATOR);}
static void chest_click(lv_event_t *e){(void)e;tq_snapshot_t s={0};bool fresh=tq_link_snapshot(&s);chest=tq_chest_update(chest,&s,fresh,true);}
static void render(unsigned next){
 page=next;lv_obj_clean(screen);heading=info=ssid=pass=code=keyboard=open_btn=reward_bar=compass_dot=NULL;for(int i=0;i<3;i++)key_slot[i]=NULL;lv_obj_set_style_bg_color(screen,lv_color_hex(bg[theme]),0);
 heading=label("TREASURE QUEST OS",12,5);lv_obj_set_style_text_color(heading,lv_color_hex(accent[theme]),0);lv_obj_set_style_text_font(heading,&lv_font_montserrat_16,0);
 if(page==0){
  info=label("Not paired",285,7);lv_obj_set_width(info,343);lv_label_set_long_mode(info,LV_LABEL_LONG_DOT);
  tile("ADVENTURE","Mission journal",12,32,148,1);tile("COMPASS","GPS direction",168,32,148,2);tile("THEMES","Six styles",324,32,148,3);tile("PAIR Wi-Fi","Android link",480,32,148,4);
  tile("TREASURE","Virtual chest",12,100,148,5);tile("DIAGNOSTICS","Device status",168,100,148,6);tile("AUDIO","Narrator on phone",324,100,304,7);
 }else{
  button("HOME",536,4,94,32,nav,(void *)(uintptr_t)0);
  if(page==4){
   ssid=field("Wi-Fi SSID",8,39,204,32,false);pass=field("Wi-Fi password",220,39,204,63,true);button("CONNECT",432,39,198,38,connect_click,NULL);code=field("TQ5:IP:PORT:KEY",8,80,622,100,true);info=label("WPA2 hotspot | key in Android ESP32 tile",8,130);
   keyboard=lv_keyboard_create(screen);lv_obj_set_size(keyboard,640,94);lv_obj_align(keyboard,LV_ALIGN_BOTTOM_MID,0,0);lv_obj_add_event_cb(keyboard,hide_keyboard,LV_EVENT_READY,NULL);lv_obj_add_event_cb(keyboard,hide_keyboard,LV_EVENT_CANCEL,NULL);lv_obj_add_flag(keyboard,LV_OBJ_FLAG_HIDDEN);
  }else if(page==3){info=label(tq_theme_name(theme),20,56);button("NEXT THEME",20,94,210,60,change_theme,NULL);label("Android theme overrides while linked",245,110);}
  else if(page==5){info=label("Chest locked",20,55);open_btn=button("OPEN VIRTUAL CHEST",20,95,260,65,chest_click,NULL);label("SIMULATION ONLY",320,115);add_bar(320,139,285,100);}
  else if(page==1){card(12,39,616,122);info=label("Waiting for Android",20,51);lv_obj_set_style_text_font(info,&lv_font_montserrat_16,0);key_cards();label("Solve puzzles on Android",260,102);add_bar(260,136,350,3);}
  else if(page==2){compass();card(162,40,466,124);info=label("GPS unavailable",176,56);lv_obj_set_style_text_font(info,&lv_font_montserrat_16,0);label("North-up compass | straight-line target",176,119);}
  else{info=label(page==7?"Polish narrator and sounds on Android.":"Waiting for Android",20,65);}
 }
}
static void update(lv_timer_t *timer){
 (void)timer;tq_snapshot_t s={0};bool fresh=tq_link_snapshot(&s);chest=tq_chest_update(chest,&s,fresh,false);
 if(fresh&&theme!=s.theme&&page!=4){theme=s.theme;render(page);}
 if(!info||page==4||page==3||page==7)return;
 char buf[160];
 if(page==0)snprintf(buf,sizeof(buf),"%s | %s",fresh?"LINKED":tq_link_status(),tq_theme_name(theme));
 else if(page==1){if(!fresh)snprintf(buf,sizeof(buf),"Link lost / not paired");else if(!(s.flags&TQ_COMP_PACK))snprintf(buf,sizeof(buf),"No adventure on Android");else snprintf(buf,sizeof(buf),"Keys %u/3 | %s",(unsigned)(s.stage>3?3:s.stage),s.stage==4?"FINISHED":s.flags&TQ_COMP_UNLOCKED?"PUZZLE READY":"NAVIGATION");if(reward_bar){int value=(int)tq_ui_keys(&s,fresh);for(int i=0;i<3;i++)if(key_slot[i])lv_obj_set_style_bg_color(key_slot[i],lv_color_hex(i<value?gold[theme]:bg[theme]),0);for(int i=0;i<3;i++)if(key_slot[i])lv_obj_set_style_text_color(lv_obj_get_child(key_slot[i],0),lv_color_hex(i<value?bg[theme]:0xfaf7f0),0);if(lv_bar_get_value(reward_bar)!=value)lv_bar_set_value(reward_bar,value,LV_ANIM_ON);}}
 else if(page==2){
  if(tq_ui_gps(&s,fresh)){
   unsigned d=tq_ui_octant(s.bearing);static const int x[]={81,113,125,113,81,49,37,49};static const int y[]={58,70,96,124,136,124,96,70};
   snprintf(buf,sizeof(buf),"Target: %lu m | %s (%lu deg)",(unsigned long)s.distance,directions[d],(unsigned long)s.bearing);
   if(compass_dot){lv_obj_set_pos(compass_dot,x[d],y[d]);lv_obj_remove_flag(compass_dot,LV_OBJ_FLAG_HIDDEN);}
  }else{snprintf(buf,sizeof(buf),"GPS unavailable - use Android");if(compass_dot)lv_obj_add_flag(compass_dot,LV_OBJ_FLAG_HIDDEN);}
 }
 else if(page==5){snprintf(buf,sizeof(buf),"%s",chest==TQ_CHEST_OPEN?"TREASURE OPEN!":chest==TQ_CHEST_READY?"Ready - tap to open virtual chest":"LOCKED - finish adventure on Android");if(reward_bar){int value=chest==TQ_CHEST_OPEN?100:0;if(lv_bar_get_value(reward_bar)!=value)lv_bar_set_value(reward_bar,value,LV_ANIM_ON);}if(open_btn){if(chest==TQ_CHEST_READY)lv_obj_remove_state(open_btn,LV_STATE_DISABLED);else lv_obj_add_state(open_btn,LV_STATE_DISABLED);}}
 else snprintf(buf,sizeof(buf),"Heap %u B | PSRAM %u B | %s",(unsigned)heap_caps_get_free_size(MALLOC_CAP_INTERNAL|MALLOC_CAP_8BIT),(unsigned)heap_caps_get_free_size(MALLOC_CAP_SPIRAM),tq_link_status());
 if(strcmp(lv_label_get_text(info),buf))lv_label_set_text(info,buf);
 if(fresh&&last_stage!=s.stage){if(last_stage!=255&&s.stage>last_stage&&page==1){lv_obj_set_style_text_color(info,lv_color_hex(accent[theme]),0);}last_stage=s.stage;}else if(!fresh)last_stage=255;
}
void tq_ui_start(void){screen=lv_screen_active();lv_obj_remove_style_all(screen);lv_obj_set_style_bg_opa(screen,LV_OPA_COVER,0);render(0);lv_timer_create(update,250,NULL);}
