package ee.noor.prayer;

import android.content.*;
import org.json.*;
import java.time.*;
import java.io.*;

final class Store {
    static final String[] NAMES={"Fajr","Dhuhr","Asr","Maghrib","Isha"};
    static final ZoneId ZONE=ZoneId.of("Europe/Tallinn");
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("noor",Context.MODE_PRIVATE);}
    static SharedPreferences cache(Context c){return c.getSharedPreferences("calendar",Context.MODE_PRIVATE);}
    static JSONObject config(Context c){try{return new JSONObject(prefs(c).getString("noor-prefs","{}"));}catch(Exception e){return new JSONObject();}}
    static String rule(Context c){return config(c).optString("latitude","3");}
    static final String[] VOICES={"a9","a1","a2","a11-mansour-al-zahrani","a4","a7","abdul-basit"};
    static boolean validVoice(String v){for(String id:VOICES)if(id.equals(v))return true;return false;}
    static String voice(Context c){String v=config(c).optString("voice","a9");return validVoice(v)?v:"a9";}
    static String audioUrl(String id){return id.equals("abdul-basit")?"https://www.ayouby.com/multimedia/Call_of_Prayer/Athan_AB.mp3":"https://cdn.aladhan.com/audio/adhans/"+id+".mp3";}
    static String mode(Context c,String prayer){JSONObject a=config(c).optJSONObject("alarms");String mode=(a==null?"loud":a.optString(prayer,"loud")).trim().toLowerCase(java.util.Locale.ROOT);if(mode.equals("quite"))mode="quiet";if(mode.equals("muted"))mode="silent";return mode.equals("loud")||mode.equals("quiet")||mode.equals("silent")?mode:"silent";}
    static JSONObject day(Context c,LocalDate d,String rule){try{return new JSONObject(cache(c).getString(rule+"|"+d,"{}"));}catch(Exception e){return new JSONObject();}}
    static long time(JSONObject day,String prayer){try{return OffsetDateTime.parse(day.getJSONObject("timings").getString(prayer)).toInstant().toEpochMilli();}catch(Exception e){return -1;}}
    static File audio(Context c,String voice){return new File(c.getFilesDir(),voice+".mp3");}
    static boolean audioReady(Context c){return audio(c,voice(c)).length()>1024;}
    static long next(Context c,String prayer){LocalDate d=LocalDate.now(ZONE),expiry;String rule=rule(c);try{expiry=LocalDate.parse(cache(c).getString("expiry-"+rule,""));}catch(Exception e){return -1;}long now=System.currentTimeMillis();for(int i=0;i<400&&!d.plusDays(i).isAfter(expiry);i++){long t=time(day(c,d.plusDays(i),rule),prayer);if(t>now+1000)return t;}return -1;}
    static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false);}
}
