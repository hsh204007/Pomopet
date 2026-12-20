package com.pomopet.app;

/** Room coordinates, sampled from elapsed time so dropped frames don't slow the game. */
final class FetchMotion {
    static final float HOME_X=255, HOME_Y=282;
    static final int END=2640;
    float x,y,size,ballX,ballY,ballSize,stride,lean,dip,spin;
    private float fromX,fromY,target;

    void launch(float x,float y,float destination){
        fromX=x;
        fromY=y;
        target=Math.max(48,Math.min(272,destination));
    }
    private static float phase(long ms,int start,int end){
        return Math.max(0,Math.min(1,(ms-start)/(float)(end-start)));
    }
    private static float ease(float t){return t*t*(3-2*t);}
    private static float arc(float t){return 4*t*(1-t);}
    private static float mix(float a,float b,float t){return a+(b-a)*t;}

    void sample(long ms,float fullSize,boolean cat){
        float out=phase(ms,230,1060), back=phase(ms,1410,2240);
        float distance=ease(out)-ease(back);
        float run=arc(out)-arc(back);
        stride=(float)Math.sin((out+back)*Math.PI*8)*run;
        lean=Math.signum(target-160)*run*10;
        dip=arc(phase(ms,1060,1410));
        size=mix(fullSize,.56f,distance);
        x=mix(160,target,distance);
        y=269-24*distance-8*Math.abs(stride);
        float flight=phase(ms,0,660), bounce=phase(ms,660,900);
        float lift=ease(phase(ms,1190,1410)), drop=phase(ms,2240,END);
        float mouthY=y+size*((cat?-76:-70)+dip*26);
        float landY=247;
        ballX=mix(mix(fromX,target,flight),x,lift);
        ballY=mix(mix(fromY,landY,flight)-Math.min(115,Math.max(0,fromY-20))*arc(flight)
                  -15*arc(bounce),mouthY,lift);
        ballX=mix(ballX,HOME_X,drop);
        ballY=mix(ballY,HOME_Y,drop)-14*arc(drop)-6*arc(phase(ms,2500,END));
        ballSize=mix(mix(34,23,flight),30*size,lift);
        ballSize=mix(ballSize,34,drop);
        spin=Math.signum(target-fromX)*360*flight+360*drop;
    }
}
