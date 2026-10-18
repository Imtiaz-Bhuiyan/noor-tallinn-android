package ee.noor.prayer;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.*;

public class WaqtWidget extends AppWidgetProvider {
    private static PendingIntent pending(Context c,int id){return PendingIntent.getBroadcast(c,800+id,new Intent(c,WaqtWidget.class).setAction("ee.noor.WIDGET."+id),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){update(c);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){update(c);}
    @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);if(i.getAction()!=null&&i.getAction().startsWith("ee.noor.WIDGET."))update(c);}
    @Override public void onDisabled(Context c){AlarmManager a=c.getSystemService(AlarmManager.class);a.cancel(pending(c,0));a.cancel(pending(c,1));}
    static int layout(float width,float height){return width>=260&&height>=220?R.layout.waqt_widget_expanded:width>=200&&height>=92?R.layout.waqt_widget:R.layout.waqt_widget_compact;}
    private static int background(String theme){switch(theme){case "fajr":return R.drawable.widget_bg_fajr;case "dhuhr":return R.drawable.widget_bg_dhuhr;case "daylight":return R.drawable.widget_bg_daylight;case "asr":return R.drawable.widget_bg_asr;case "maghrib":return R.drawable.widget_bg_maghrib;default:return R.drawable.widget_bg_isha;}}
    static RemoteViews views(Context c,Waqt w,float width,float height){
        int layout=layout(width,height);if(layout==R.layout.waqt_widget_expanded&&height<220*c.getResources().getConfiguration().fontScale)layout=R.layout.waqt_widget;boolean compact=layout==R.layout.waqt_widget_compact,expanded=layout==R.layout.waqt_widget_expanded;
        RemoteViews v=new RemoteViews(c.getPackageName(),layout);Restrictions.Window caution=Restrictions.active(c);
        v.setInt(R.id.widget_root,"setBackgroundResource",background(w==null?"isha":w.theme));
        v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,802,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        String name=w==null?"Open Noor":w.name.equals("Between prayers")?"Until Dhuhr":w.name;
        v.setTextViewText(R.id.widget_name,name+(compact?(caution==null?" · Tallinn":" · Nafl caution"):""));
        v.setViewVisibility(R.id.widget_timer,w==null?View.GONE:View.VISIBLE);
        if(w!=null){v.setChronometerCountDown(R.id.widget_timer,true);v.setChronometer(R.id.widget_timer,SystemClock.elapsedRealtime()+w.end-System.currentTimeMillis(),null,true);}
        v.setProgressBar(R.id.widget_progress,100,w==null?0:w.percent(),false);
        if(!compact){
            v.setImageViewResource(R.id.widget_art,w!=null&&!w.theme.equals("isha")?R.drawable.widget_sun:R.drawable.ic_noor);
            v.setTextViewText(R.id.widget_label,w!=null&&w.name.equals("Between prayers")?"FAJR HAS ENDED · TALLINN":"CURRENT WAQT · TALLINN");
            v.setTextViewText(R.id.widget_range,w==null?"Download times in Settings":Waqt.clock(w.start)+" — "+Waqt.clock(w.end));
            v.setViewVisibility(R.id.widget_range,height>=110?View.VISIBLE:View.GONE);
            if(height<110&&caution!=null)v.setTextViewText(R.id.widget_label,"NAFL CAUTION · "+caution.name.replace(" precaution",""));
            v.setTextViewText(R.id.widget_warning,caution==null?"":"Nafl caution · "+caution.name.replace(" precaution","")+" until "+Waqt.clock(caution.end));
            v.setViewVisibility(R.id.widget_warning,caution==null||height<110?View.GONE:View.VISIBLE);
        }
        if(expanded){JSONObject day=Store.day(c,LocalDate.now(Store.ZONE),Store.rule(c));int[] ids={R.id.widget_prayer_0,R.id.widget_prayer_1,R.id.widget_prayer_2,R.id.widget_prayer_3,R.id.widget_prayer_4};for(int i=0;i<5;i++){long t=Store.time(day,Store.NAMES[i]);v.setTextViewText(ids[i],Store.NAMES[i]+"\n"+(t>0?Waqt.clock(t):"—"));v.setTextColor(ids[i],w!=null&&w.name.equals(Store.NAMES[i])?0xffd1e7a8:0xfff1ebcf);}}
        return v;
    }
    static RemoteViews responsive(Context c,Waqt w,Bundle options){
        if(Build.VERSION.SDK_INT>=31){ArrayList<SizeF> sizes=options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);if(sizes!=null&&!sizes.isEmpty()){
            Map<SizeF,RemoteViews> mapping=new LinkedHashMap<>();for(SizeF size:sizes){if(size.getWidth()>0&&size.getHeight()>0)mapping.put(size,views(c,w,size.getWidth(),size.getHeight()));if(mapping.size()==16)break;}if(!mapping.isEmpty())return new RemoteViews(mapping);
        }}
        int minW=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,220),maxW=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,minW),minH=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,100),maxH=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,minH);
        return new RemoteViews(views(c,w,maxW,minH),views(c,w,minW,maxH));
    }
    static synchronized void update(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);int[] ids=m.getAppWidgetIds(new ComponentName(c,WaqtWidget.class));if(ids.length==0)return;Waqt w=Waqt.current(c);
        for(int id:ids)m.updateAppWidget(id,responsive(c,w,m.getAppWidgetOptions(id)));
        AlarmManager a=c.getSystemService(AlarmManager.class);a.cancel(pending(c,0));a.cancel(pending(c,1));
        if(w!=null){long refresh=System.currentTimeMillis()+60000,boundary=Restrictions.nextBoundary(c,w.end)+100;
            try{if(Scheduler.permitted(c))a.setExact(AlarmManager.RTC,refresh,pending(c,0));else a.set(AlarmManager.RTC,refresh,pending(c,0));}catch(SecurityException e){a.set(AlarmManager.RTC,refresh,pending(c,0));}
            try{if(Scheduler.permitted(c))a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,boundary,pending(c,1));else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,boundary,pending(c,1));}catch(SecurityException e){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,boundary,pending(c,1));}
        }
    }
}
