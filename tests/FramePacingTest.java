package com.pomopet.app;
public final class FramePacingTest {
    public static void main(String[] args){
        if(FramePacing.delay(7999,false,false)!=50 || FramePacing.delay(8000,false,false)!=-1 ||
           FramePacing.delay(9000,false,true)!=66 || FramePacing.delay(9000,true,false)!=0 ||
           FramePacing.delay(9000,true,true)!=0)throw new AssertionError();
    }
}
