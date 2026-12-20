package com.pomopet.app;

import android.app.*;
import android.content.*;
import android.os.*;

/** Keeps the screen-state receiver alive for a user-started deep-focus session. */
public final class DeepFocusService extends Service {
    static DeepFocusService active;
    private static final String CHANNEL="deep_focus";
    private Store store;
    private boolean registered, intentionalStop;
    void endSession(){intentionalStop=true;stopSelf();}
    private final BroadcastReceiver screen=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            String action=i.getAction();
            if(Intent.ACTION_SCREEN_OFF.equals(action)) update(true);
            else if(Intent.ACTION_SCREEN_ON.equals(action)) update(false);
        }
    };
    @Override public void onCreate(){super.onCreate();store=new Store(this);active=this;
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);filter.addAction(Intent.ACTION_SCREEN_ON);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,Context.RECEIVER_EXPORTED);else registerReceiver(screen,filter);
        registered=true;
    }
    @Override public int onStartCommand(Intent i,int flags,int id){
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"딥 포커스 진행",NotificationManager.IMPORTANCE_LOW));
        startForeground(32,notification());
        intentionalStop=false;
        if(!store.deepArmed()){endSession();return START_NOT_STICKY;}
        refreshScreen();return START_NOT_STICKY;
    }
    private Notification notification(){
        Intent launch=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open=PendingIntent.getActivity(this,32,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ic_paw).setContentTitle("뽀모펫 · 딥 포커스")
            .setContentText(store.deepCounting()?"화면을 끈 동안 집중 중":"화면을 끄면 시간이 흘러요")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).build();
    }
    void refreshScreen(){update(!getSystemService(PowerManager.class).isInteractive());}
    private void update(boolean off){
        if(!store.deepArmed()){endSession();return;}
        store.screenChanged(off);
        if(store.finishIfDue()){TimerReceiver.schedule(this,store);TimerReceiver.notifyDone(this,store,false);endSession();return;}
        TimerReceiver.schedule(this,store);
        try{getSystemService(NotificationManager.class).notify(32,notification());}catch(SecurityException ignored){}
    }
    @Override public void onDestroy(){if(registered)unregisterReceiver(screen);active=null;if(!intentionalStop)store.suspendDeep();TimerReceiver.schedule(this,store);stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
