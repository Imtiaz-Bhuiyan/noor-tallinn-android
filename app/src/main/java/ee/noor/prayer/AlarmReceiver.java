package ee.noor.prayer;
import android.content.*;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){String prayer=i.getStringExtra("prayer");long at=i.getLongExtra("at",0);boolean test="Test".equals(prayer);boolean sound=test||(Store.enabled(c)&&!Store.mode(c,prayer).equals("silent"));long delay=System.currentTimeMillis()-at;String key="fired-"+prayer;
        if(sound&&delay>=0&&delay<10*60*1000&&Store.prefs(c).getLong(key,0)!=at){Store.prefs(c).edit().putLong(key,at).apply();try{c.startForegroundService(new Intent(c,AdhanService.class).putExtra("prayer",prayer));}catch(RuntimeException e){Store.prefs(c).edit().putString("lastError","Android blocked playback. Open Noor and check alarm and battery settings.").apply();}}
        // One future exact alarm per prayer; no continuously running process.
        Scheduler.reschedule(c);
    }
}
