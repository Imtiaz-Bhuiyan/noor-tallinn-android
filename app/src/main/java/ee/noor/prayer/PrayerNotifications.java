package ee.noor.prayer;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.time.*;
import java.util.Arrays;
import org.json.JSONObject;

/** Prayer-start reminders are independent of the optional adhan playback service. */
final class PrayerNotifications {
    static final String CHANNEL="prayer-start-reminders";
    static int id(String prayer){int index=Arrays.asList(Store.NAMES).indexOf(prayer);return index<0?109:100+index;}
    static long end(Context c,String prayer,long at){
        LocalDate d=Instant.ofEpochMilli(at).atZone(Store.ZONE).toLocalDate();
        JSONObject day=Store.day(c,d,Store.rule(c));
        String target=switch(prayer){case "Fajr"->"Sunrise";case "Dhuhr"->"Asr";case "Asr"->"Maghrib";case "Maghrib"->"Isha";case "Isha"->"Fajr";default->"";};
        return Store.time("Isha".equals(prayer)?Store.day(c,d.plusDays(1),Store.rule(c)):day,target);
    }
    static void show(Context c,String prayer,long at){
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Prayer start reminders",NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("A visual reminder for every prayer, including Quiet and Silent. Adhan volume is controlled separately in Noor.");
        channel.setSound(null,null);channel.enableVibration(false);manager.createNotificationChannel(channel);
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        if(!manager.areNotificationsEnabled())return;
        long until=end(c,prayer,at);
        String detail=until>at?Waqt.clock(at)+" – "+Waqt.clock(until)+("Isha".equals(prayer)?" (next day)":"")+" · timetable interval":"Open Noor for prayer times.";
        if(!Store.mode(c,prayer).equals("silent")&&!Store.audioReady(c))detail+=" · Adhan not downloaded";
        PendingIntent open=PendingIntent.getActivity(c,id(prayer),new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder reminder=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_noor).setContentTitle(prayer+" has started").setContentText(detail).setStyle(new Notification.BigTextStyle().bigText(detail)).setContentIntent(open).setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER).setWhen(at).setShowWhen(true);
        if(until>at)reminder.setTimeoutAfter(Math.max(1000,until-System.currentTimeMillis()));
        manager.notify(id(prayer),reminder.build());
    }
}
