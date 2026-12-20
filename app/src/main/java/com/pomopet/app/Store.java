package com.pomopet.app;

import android.content.*;
import android.os.SystemClock;
import java.util.*;
import java.text.SimpleDateFormat;

final class Store {
    final SharedPreferences p;
    private static boolean initialized;
    Store(Context c){p=c.getSharedPreferences("pomopet",Context.MODE_PRIVATE);
        // A dead process cannot prove the screen remained off. Preserve only confirmed intervals.
        if(!initialized){initialized=true;if(deepArmed())p.edit().putBoolean("deep_armed",false).putLong("deep_anchor",-1).putInt("left",DeepClock.seconds(p.getLong("deep_ms",duration()*1000L))).commit();}
    }
    boolean deepMode(){return p.getBoolean("deep_mode",false);}
    boolean deepArmed(){return p.getBoolean("deep_armed",false);}
    boolean deepCounting(){return deepArmed()&&p.getLong("deep_anchor",-1)>=0;}
    long deepRemaining(){return DeepClock.remaining(p.getLong("deep_ms",duration()*1000L),p.getLong("deep_anchor",-1),SystemClock.elapsedRealtime());}
    long deepDeadline(){return p.getLong("deep_anchor",-1)+p.getLong("deep_ms",duration()*1000L);}
    void screenChanged(boolean off){if(!deepArmed())return;long anchor=p.getLong("deep_anchor",-1);if(off&&anchor<0)p.edit().putLong("deep_anchor",SystemClock.elapsedRealtime()).commit();else if(!off&&anchor>=0)p.edit().putLong("deep_ms",deepRemaining()).putLong("deep_anchor",-1).commit();}
    void suspendDeep(){if(deepArmed())pause();}
    private SharedPreferences.Editor clearDeep(SharedPreferences.Editor e){return e.putBoolean("deep_armed",false).putLong("deep_anchor",-1).remove("deep_ms");}
    int coins(){return p.getInt("coins",100);} int xp(){return p.getInt("xp",0);} int level(){return 1+xp()/100;}
    int happy(){return p.getInt("happy",100);} int sessions(){return p.getInt("sessions",0);}
    String pet(){return "cat".equals(p.getString("pet","dog"))?"cat":"dog";} String name(){return p.getString("name","뽀모");}
    boolean rest(){return p.getBoolean("rest",false);} boolean running(){return deepArmed()||p.getLong("end",0)>0;}
    int focus(){return p.getInt("focus",25);} int breakMin(){return p.getInt("break",5);}
    int duration(){return p.getInt("duration",(rest()?breakMin():focus())*60);}
    int left(){if(deepArmed())return DeepClock.seconds(deepRemaining());long end=p.getLong("end",0);return end>0?(int)Math.max(0,(end-System.currentTimeMillis()+999)/1000):p.getInt("left",duration());}
    String date(int offset){Calendar c=Calendar.getInstance();c.add(Calendar.DAY_OF_YEAR,offset);return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(c.getTime());}
    int minutes(String date){return p.getInt("min_"+date,0);} int count(String date){return p.getInt("num_"+date,0);}
    int streak(){int n=0, offset=minutes(date(0))>0?0:-1;while(n<3650 && minutes(date(offset-n))>0)n++;return n;}
    void start(){if(running())return;if(deepMode()&&!rest()){long ms=p.getLong("deep_ms",left()*1000L);p.edit().putLong("end",0).putBoolean("deep_armed",true).putLong("deep_ms",ms).putLong("deep_anchor",-1).commit();}else p.edit().remove("deep_ms").putLong("end",System.currentTimeMillis()+left()*1000L).apply();}
    void pause(){int n=left();if(deepArmed()){long ms=deepRemaining();clearDeep(p.edit()).putLong("deep_ms",ms).putInt("left",DeepClock.seconds(ms)).putLong("end",0).commit();}else p.edit().putInt("left",n).putLong("end",0).apply();}
    void reset(boolean penalty,boolean next){boolean b=next?!rest():rest();int n=(b?breakMin():focus())*60;SharedPreferences.Editor e=clearDeep(p.edit()).putBoolean("rest",b).putInt("duration",n).putInt("left",n).putLong("end",0);if(penalty&&!rest()&&left()<duration())e.putInt("happy",Math.max(0,happy()-5));e.apply();}
    // One process, main-thread callbacks. Clear deadline and apply reward in a single transaction.
    boolean finishIfDue(){if(!running()||left()>0)return false;boolean wasRest=rest();int n=(wasRest?focus():breakMin())*60;SharedPreferences.Editor e=clearDeep(p.edit()).putLong("end",0).putBoolean("rest",!wasRest).putInt("left",n).putInt("duration",n);
      e.putBoolean("completion_pending",true).putBoolean("completion_rest",wasRest).putInt("completion_minutes",wasRest?0:duration()/60);
      if(!wasRest){int m=duration()/60;String day=date(0);e.putInt("coins",coins()+m*2).putInt("xp",xp()+m).putInt("happy",Math.min(100,happy()+5)).putInt("sessions",sessions()+1).putInt("min_"+day,minutes(day)+m).putInt("num_"+day,count(day)+1);}e.commit();return true;}
    boolean owned(String key){return p.getBoolean("owned_"+key,false);} boolean equipped(String key){
        // Older saves could have both neck items active. Preserve the visible scarf.
        if("collar".equals(key) && p.getBoolean("eq_bandana",false))return false;
        return p.getBoolean("eq_"+key,false);
    }
    boolean buy(String key,int price){if(owned(key)||coins()<price)return false;p.edit().putBoolean("owned_"+key,true).putInt("coins",coins()-price).apply();return true;}
    void equip(String key){if(!owned(key))return;boolean on=!equipped(key);SharedPreferences.Editor e=p.edit();if(key.equals("collar")||key.equals("bandana"))e.putBoolean("eq_collar",false).putBoolean("eq_bandana",false);e.putBoolean("eq_"+key,on).apply();}
}
