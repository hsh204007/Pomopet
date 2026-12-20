package com.pomopet.app;

public class DeepClockTest {
    static void eq(long expect,long got){if(expect!=got)throw new AssertionError(expect+" != "+got);}
    public static void main(String[] args){
        long ms=25000;
        eq(25000,DeepClock.remaining(ms,-1,20000)); // screen on: wait
        ms=DeepClock.remaining(ms,20000,25400); // off for 5.4s
        eq(19600,ms);
        eq(19600,DeepClock.remaining(ms,-1,50000)); // screen on again
        ms=DeepClock.remaining(ms,50000,59750); // off for 9.75s
        eq(9850,ms);
        eq(10,DeepClock.seconds(ms));
        eq(0,DeepClock.remaining(ms,70000,90000));
        eq(0,DeepClock.seconds(0));
        eq(1,DeepClock.seconds(1));
        eq(ms,DeepClock.remaining(ms,70000,60000));
        System.out.println("DeepClock: PASS");
    }
}
