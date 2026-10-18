package ee.noor.prayer;

import android.content.Context;
import org.json.JSONObject;
import java.time.*;
import java.time.format.DateTimeFormatter;

final class Waqt {
    final String name, theme;
    final long start, end;
    Waqt(String name, String theme, long start, long end) { this.name=name; this.theme=theme; this.start=start; this.end=end; }
    static Waqt current(Context c) {
        long now=System.currentTimeMillis(); LocalDate d=LocalDate.now(Store.ZONE); String rule=Store.rule(c);
        JSONObject day=Store.day(c,d,rule), previous=Store.day(c,d.minusDays(1),rule), next=Store.day(c,d.plusDays(1),rule);
        String[] names={"Isha","Fajr","Between prayers","Dhuhr","Asr","Maghrib","Isha"};
        String[] themes={"isha","fajr","daylight","dhuhr","asr","maghrib","isha"};
        long[] edges={Store.time(previous,"Isha"),Store.time(day,"Fajr"),Store.time(day,"Sunrise"),Store.time(day,"Dhuhr"),Store.time(day,"Asr"),Store.time(day,"Maghrib"),Store.time(day,"Isha"),Store.time(next,"Fajr")};
        for(int i=0;i<7;i++) if(edges[i]>0 && edges[i+1]>edges[i] && now>=edges[i] && now<edges[i+1]) return new Waqt(names[i],themes[i],edges[i],edges[i+1]);
        return null;
    }
    static String clock(long at) { return Instant.ofEpochMilli(at).atZone(Store.ZONE).format(DateTimeFormatter.ofPattern("h:mm a",java.util.Locale.ENGLISH)); }
    static String remaining(long end) { long s=Math.max(0,(end-System.currentTimeMillis()+999)/1000); return String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",s/3600,s%3600/60,s%60); }
    int percent() { return (int)Math.max(0,Math.min(100,(end-System.currentTimeMillis())*100/(end-start))); }
}
