package com.pomopet.app;
import android.app.*;
import android.content.*;
import android.os.Build;

public class TimerReceiver extends BroadcastReceiver {
    static PendingIntent intent(Context c){return PendingIntent.getBroadcast(c,22,new Intent(c,TimerReceiver.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    static void schedule(Context c,Store s){AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);a.cancel(intent(c));if(s.deepArmed()){if(s.deepCounting())a.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,s.deepDeadline(),intent(c));}else if(s.running())a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,s.p.getLong("end",0),intent(c));}
    @Override public void onReceive(Context c,Intent i){Store s=new Store(c);boolean rest=s.rest();if(s.deepArmed()&&DeepFocusService.active!=null){DeepFocusService.active.refreshScreen();return;}if(s.finishIfDue()){schedule(c,s);notifyDone(c,s,rest);}else if(s.running())schedule(c,s);}
    static void notifyDone(Context c,Store s,boolean rest){if(!s.p.getBoolean("notifications",true))return;NotificationManager n=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);if(Build.VERSION.SDK_INT>=26)n.createNotificationChannel(new NotificationChannel("timer","집중 타이머",NotificationManager.IMPORTANCE_DEFAULT));PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"timer"):new Notification.Builder(c);try{n.notify(11,b.setSmallIcon(R.drawable.ic_paw).setContentTitle(rest?"휴식 완료":"집중 완료!").setContentText(rest?"다시 집중해 볼까요?":"뽀모펫이 성장했어요.").setContentIntent(open).setAutoCancel(true).build());}catch(SecurityException ignored){} }
}
