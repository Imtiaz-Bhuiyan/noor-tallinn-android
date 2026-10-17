package ee.noor.prayer;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.View;
import android.widget.RemoteViews;

public class WaqtWidget extends AppWidgetProvider {
    private static PendingIntent pending(Context c,int id) { return PendingIntent.getBroadcast(c,800+id,new Intent(c,WaqtWidget.class).setAction("ee.noor.WIDGET."+id),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT); }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids) { update(c); }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options) { update(c); }
    @Override public void onReceive(Context c,Intent i) { super.onReceive(c,i); if(i.getAction()!=null&&i.getAction().startsWith("ee.noor.WIDGET."))update(c); }
    @Override public void onDisabled(Context c) { AlarmManager a=c.getSystemService(AlarmManager.class);a.cancel(pending(c,0));a.cancel(pending(c,1)); }
    static synchronized void update(Context c) {
        AppWidgetManager m=AppWidgetManager.getInstance(c); int[] ids=m.getAppWidgetIds(new ComponentName(c,WaqtWidget.class));if(ids.length==0)return;
        Waqt w=Waqt.current(c); RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.waqt_widget);
        v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,802,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        v.setImageViewBitmap(R.id.widget_art,WaqtArt.bitmap(w==null?"isha":w.theme));
        v.setTextViewText(R.id.widget_name,w==null?"Open Noor to set up":w.name);
        v.setTextViewText(R.id.widget_label,w!=null&&w.name.equals("Between prayers")?"UNTIL DHUHR · TALLINN":"CURRENT WAQT · TALLINN");
        v.setTextViewText(R.id.widget_range,w==null?"Download offline times in Settings":Waqt.clock(w.start)+"  —  "+Waqt.clock(w.end));
        v.setViewVisibility(R.id.widget_timer,w==null?View.GONE:View.VISIBLE);
        if(w!=null){v.setChronometerCountDown(R.id.widget_timer,true);v.setChronometer(R.id.widget_timer,SystemClock.elapsedRealtime()+w.end-System.currentTimeMillis(),null,true);}
        v.setProgressBar(R.id.widget_progress,100,w==null?0:w.percent(),false);m.updateAppWidget(ids,v);
        AlarmManager a=c.getSystemService(AlarmManager.class);a.cancel(pending(c,0));a.cancel(pending(c,1));
        if(w!=null){
            // Refresh the bar while awake; only the next interval boundary may wake the device.
            try{if(Scheduler.permitted(c))a.setExact(AlarmManager.RTC,System.currentTimeMillis()+60000,pending(c,0));else a.set(AlarmManager.RTC,System.currentTimeMillis()+60000,pending(c,0));}catch(SecurityException e){a.set(AlarmManager.RTC,System.currentTimeMillis()+60000,pending(c,0));}
            try{if(Scheduler.permitted(c))a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,w.end+100,pending(c,1));else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,w.end+100,pending(c,1));}catch(SecurityException e){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,w.end+100,pending(c,1));}
        }
    }
}
