package ee.noor.prayer;

import android.app.*;
import android.content.*;
import android.os.Build;

final class Scheduler {
    static boolean permitted(Context c){return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
    static PendingIntent pending(Context c,int id,long at){return PendingIntent.getBroadcast(c,id,new Intent(c,AlarmReceiver.class).setAction("ee.noor.PRAYER."+id).putExtra("prayer",Store.NAMES[id]).putExtra("at",at),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    static synchronized void reschedule(Context c){WaqtWidget.update(c);AlarmManager a=c.getSystemService(AlarmManager.class);for(int i=0;i<5;i++){a.cancel(pending(c,i,0));if(!Store.enabled(c)||!permitted(c)||Store.mode(c,Store.NAMES[i]).equals("silent")||!Store.audioReady(c))continue;long at=Store.next(c,Store.NAMES[i]);if(at>0){try{a.setAlarmClock(new AlarmManager.AlarmClockInfo(at,PendingIntent.getActivity(c,50,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE)),pending(c,i,at));}catch(SecurityException e){Store.prefs(c).edit().putBoolean("enabled",false).apply();}}}}
    static void test(Context c){if(!permitted(c))throw new IllegalStateException("Allow Alarms & reminders first.");if(!Store.audioReady(c))throw new IllegalStateException("Download the selected adhan first.");long at=System.currentTimeMillis()+15000;PendingIntent p=PendingIntent.getBroadcast(c,99,new Intent(c,AlarmReceiver.class).setAction("ee.noor.TEST").putExtra("prayer","Test").putExtra("at",at),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(at,PendingIntent.getActivity(c,50,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE)),p);}
}
