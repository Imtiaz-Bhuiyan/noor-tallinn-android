package ee.noor.prayer;

import android.content.Context;
import org.json.*;
import java.time.LocalDate;
import java.util.*;

final class Restrictions {
    static final class Window {
        final String id,name;final long start,end;
        Window(String id,String name,long start,long end){this.id=id;this.name=name;this.start=start;this.end=end;}
    }
    static int margin(JSONObject prefs,String key,int fallback,int max){return Math.max(5,Math.min(max,prefs.optInt(key,fallback)));}
    static List<Window> windows(JSONObject day,JSONObject prefs){
        List<Window> list=new ArrayList<>();long sunrise=Store.time(day,"Sunrise"),noon=Store.time(day,"Dhuhr"),sunset=Store.time(day,"Sunset");if(sunset<=0)sunset=Store.time(day,"Maghrib");
        if(sunrise>0)list.add(new Window("sunrise","Sunrise precaution",sunrise,sunrise+margin(prefs,"sunriseMargin",20,60)*60000L));
        String school=prefs.optString("restrictionSchool","shafii");boolean friday=sunrise>0&&java.time.Instant.ofEpochMilli(sunrise).atZone(Store.ZONE).getDayOfWeek()==java.time.DayOfWeek.FRIDAY;
        if(!school.equals("maliki")&&!(school.equals("shafii")&&friday)&&noon>0)list.add(new Window("noon","Solar-noon precaution",noon-margin(prefs,"noonMargin",10,30)*60000L,noon));
        if(sunset>0)list.add(new Window("sunset","Sunset precaution",sunset-margin(prefs,"sunsetMargin",20,60)*60000L,sunset));return list;
    }
    static Window active(JSONObject day,JSONObject prefs,JSONObject completed,long now){
        for(Window w:windows(day,prefs))if(now>=w.start&&now<w.end)return w;
        for(String name:new String[]{"Fajr","Asr"}){long start=Store.time(day,name),end=Store.time(day,name.equals("Fajr")?"Sunrise":"Sunset");if(end<=0)end=Store.time(day,"Maghrib");if(completed.optBoolean(name,false)&&start>0&&now>=start&&now<end)return new Window("after-"+name.toLowerCase(java.util.Locale.ROOT),"After "+name+" · nafl caution",start,end);}return null;
    }
    static JSONObject completed(Context c){try{return new JSONObject(Store.prefs(c).getString("noor-history","{}")).optJSONObject(LocalDate.now(Store.ZONE).toString());}catch(Exception ignored){return null;}}
    static Window active(Context c){JSONObject completed=completed(c);return active(Store.day(c,LocalDate.now(Store.ZONE),Store.rule(c)),Store.config(c),completed==null?new JSONObject():completed,System.currentTimeMillis());}
    static long nextBoundary(Context c,long fallback){long now=System.currentTimeMillis(),next=fallback;JSONObject day=Store.day(c,LocalDate.now(Store.ZONE),Store.rule(c));for(Window w:windows(day,Store.config(c)))for(long edge:new long[]{w.start,w.end})if(edge>now&&edge<next)next=edge;return next;}
}
