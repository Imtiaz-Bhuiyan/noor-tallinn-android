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
    static RemoteViews views(Context c,Waqt w,float width,float height){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.waqt_widget);
        v.setImageViewBitmap(R.id.widget_face,DotWidget.render(c,w,width,height));
        v.setContentDescription(R.id.widget_face,"Noor Tallinn prayer timetable. "+(w==null?"Open Noor to download times.":"Current prayer: "+w.name+". Ends "+Waqt.clock(w.end))+". Tap to open Noor.");
        v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,802,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }
    static RemoteViews responsive(Context c,Waqt w,Bundle options){
        if(Build.VERSION.SDK_INT>=31){ArrayList<SizeF> sizes=options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);if(sizes!=null&&!sizes.isEmpty()){
            Map<SizeF,RemoteViews> mapping=new LinkedHashMap<>();for(SizeF size:sizes){if(size.getWidth()>0&&size.getHeight()>0)mapping.put(size,views(c,w,size.getWidth(),size.getHeight()));if(mapping.size()==4)break;}if(!mapping.isEmpty())return new RemoteViews(mapping);
        }}
        int minW=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,330),maxW=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,minW),minH=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,165),maxH=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,minH);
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
