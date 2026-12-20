package com.pomopet.app;

/** A reversible, monotonic focus transition. No Android dependencies. */
final class FocusMotion {
    static final long DURATION_MS=1200;
    static float clamp(float x){return Math.max(0f,Math.min(1f,x));}
    static float progress(long now,long start,float from,float to){
        float distance=Math.abs(to-from);
        if(distance<0.0001f)return to;
        float f=clamp((now-start)/(DURATION_MS*distance));
        return from+(to-from)*f;
    }
    static float ease(float x){x=clamp(x);return x*x*(3f-2f*x);}
    static float phase(float x,float a,float b){return ease((x-a)/(b-a));}
    static float reveal(float x){return phase(x,.14f,.47f);}
    static float open(float x){return phase(x,.43f,.92f);}
    static float settle(float x){return phase(x,.91f,1f);}
    static float pose(float x){return phase(x,0,.23f)-.6f*phase(x,.24f,.53f)-.4f*phase(x,.77f,1f);}
    static float glow(float x){return phase(x,.32f,.67f)*(1f-phase(x,.75f,1f));}
}
