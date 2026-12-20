package com.pomopet.app;

public final class FetchMotionTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void near(float a,float b){check(Math.abs(a-b)<.01f);}
    public static void main(String[] args){
        FetchMotion f=new FetchMotion();
        for(boolean cat:new boolean[]{false,true})
        for(float scale:new float[]{1.0716f,1.2084f})
        for(int start:new int[]{18,255,302})
        for(int height:new int[]{18,100,282,312})
        for(int dest:new int[]{-100,52,160,257,460}){
            f.launch(start,height,dest);
            for(int t=0;t<=FetchMotion.END;t++){
                f.sample(t,scale,cat);
                check(f.ballX>=.37f*f.ballSize && f.ballX+.37f*f.ballSize<=320);
                check(f.ballY>=.37f*f.ballSize && f.ballY+.37f*f.ballSize<=330);
                check(f.x-78*f.size>=0 && f.x+78*f.size<=320);
                if(t==0){near(f.ballX,start);near(f.ballY,height);}
                if(t==1100){near(f.x,Math.max(48,Math.min(dest,272)));near(f.ballX,f.x);}
                if(t>=1410 && t<=2240){
                    near(f.x,f.ballX);near(f.ballY,f.y-f.size*(cat?76:70));
                }
            }
            near(f.x,160);near(f.y,269);near(f.size,scale);
            near(f.ballX,FetchMotion.HOME_X);near(f.ballY,FetchMotion.HOME_Y);
        }
        System.out.println("FetchMotion OK");
    }
}
