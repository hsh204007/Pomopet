package com.pomopet.app;

public final class FocusMotionTest {
    private static void near(float a,float b){if(Math.abs(a-b)>0.0001f)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        near(FocusMotion.progress(0,0,0,1),0);near(FocusMotion.progress(1200,0,0,1),1);
        near(FocusMotion.progress(600,0,0,1),.5f);near(FocusMotion.progress(600,600,.5f,0),.5f);
        near(FocusMotion.progress(900,600,.5f,0),.25f);near(FocusMotion.progress(1200,600,.5f,0),0);
        near(FocusMotion.progress(1500,1200,0,1),.25f);near(FocusMotion.progress(2000,1200,1,1),1);
        near(FocusMotion.reveal(0),0);near(FocusMotion.reveal(1),1);near(FocusMotion.open(0),0);near(FocusMotion.open(1),1);
        near(FocusMotion.pose(0),0);near(FocusMotion.pose(1),0);near(FocusMotion.glow(0),0);near(FocusMotion.glow(1),0);
        float prevReveal=0,prevOpen=0;
        for(int i=0;i<=1200;i++){
            float x=i/1200f,r=FocusMotion.reveal(x),o=FocusMotion.open(x);
            if(r<prevReveal||o<prevOpen||r<0||r>1||o<0||o>1)throw new AssertionError("nonmonotonic/out of bounds");
            prevReveal=r;prevOpen=o;
            if(!Float.isFinite(FocusMotion.pose(x)))throw new AssertionError("invalid pose");
        }
        System.out.println("PASS: endpoints, reversal, rapid restart, 1201 sampled frames");
    }
}
