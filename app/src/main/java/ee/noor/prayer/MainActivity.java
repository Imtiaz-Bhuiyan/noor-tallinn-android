package ee.noor.prayer;

import android.Manifest;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.Toast;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private WebView web;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static volatile boolean downloading=false;
    private static volatile String downloadMessage="";
    private String exportText="";
    @Override public void onCreate(Bundle state){super.onCreate(state);web=new WebView(this);setContentView(web);
        web.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.addJavascriptInterface(new Bridge(),"NoorAndroid");
        web.setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){Uri u=request.getUrl();if("app.noor.local".equals(u.getHost())){String p=u.getPath();try{if(p==null||p.contains(".."))return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));String file=p.equals("/")?"index.html":p.substring(1);String type=file.endsWith(".css")?"text/css":file.endsWith(".js")?"text/javascript":"text/html";return new WebResourceResponse(type,"UTF-8",getAssets().open(file));}catch(IOException e){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",null,new ByteArrayInputStream(new byte[0]));}}return null;}
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){Uri u=req.getUrl();if("https".equals(u.getScheme())&&"app.noor.local".equals(u.getHost()))return false;if("https".equals(u.getScheme())){try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){message("No browser available.");}}return true;}
        });web.loadUrl("https://app.noor.local/index.html");
    }
    @Override protected void onResume(){super.onResume();Scheduler.reschedule(this);updated();}
    @Override protected void onDestroy(){web.removeJavascriptInterface("NoorAndroid");web.destroy();super.onDestroy();}
    @Override public void onBackPressed(){web.evaluateJavascript("window.noorGoHome ? window.noorGoHome() : false",value->{if(!"true".equals(value))super.onBackPressed();});}
    private void updated(){runOnUiThread(()->{if(!isDestroyed())web.evaluateJavascript("if(window.nativeUpdated)window.nativeUpdated()",null);});}
    private void message(String text){runOnUiThread(()->Toast.makeText(this,text,Toast.LENGTH_LONG).show());}
    private void launch(Intent intent){runOnUiThread(()->{try{startActivity(intent);}catch(Exception e){message("Open Noor's app settings manually on this device.");}});}
    private boolean notifications(){return Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;}
    class Bridge {
        @JavascriptInterface public String get(String key){if(!key.startsWith("noor-"))return "null";return Store.prefs(MainActivity.this).getString(key,"null");}
        @JavascriptInterface public void put(String key,String value){if(key.startsWith("noor-")&&value.length()<1000000){Store.prefs(MainActivity.this).edit().putString(key,value).apply();if(key.equals("noor-history"))WaqtWidget.update(MainActivity.this);}}
        @JavascriptInterface public void settingsChanged(){Scheduler.reschedule(MainActivity.this);}
        @JavascriptInterface public String timings(String date,String rule){try{return Store.day(MainActivity.this,LocalDate.parse(date),rule).toString();}catch(Exception e){return "{}";}}
        @JavascriptInterface public void exactPermission(){if(Build.VERSION.SDK_INT>=31)launch(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));else message("Exact alarms are already allowed.");}
        @JavascriptInterface public void notificationPermission(){if(Build.VERSION.SDK_INT>=33)runOnUiThread(()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10));else message("Notifications are available; check app notification settings if muted.");}
        @JavascriptInterface public void batterySettings(){launch(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}
        @JavascriptInterface public void popupPermission(){if(Build.VERSION.SDK_INT>=34)launch(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+getPackageName())));else message("Full-screen alarms are available. Allow popups in Noor notification settings.");}
        @JavascriptInterface public void notificationSettings(){launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}
        @JavascriptInterface public void pinWidget(){runOnUiThread(()->{AppWidgetManager m=getSystemService(AppWidgetManager.class);if(m.isRequestPinAppWidgetSupported())m.requestPinAppWidget(new ComponentName(MainActivity.this,WaqtWidget.class),null,null);else message("Long-press your home screen, choose Widgets, then Noor.");});}
        @JavascriptInterface public void importHistory(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),21));}
        @JavascriptInterface public void stopAdhan(){stopService(new Intent(MainActivity.this,AdhanService.class));}
        @JavascriptInterface public boolean preview(String voice,double volume){if(!Store.validVoice(voice))return false;if(Store.audio(MainActivity.this,voice).length()<1024){message("Tap Download recordings on the Adhans page first.");return false;}runOnUiThread(()->startForegroundService(new Intent(MainActivity.this,AdhanService.class).putExtra("prayer","Preview").putExtra("voice",voice).putExtra("volume",(float)Math.max(0,Math.min(1,volume)))));return true;}
        @JavascriptInterface public void downloadRecordings(){synchronized(MainActivity.class){if(downloading)return;downloading=true;}final Context context=getApplicationContext();worker.execute(()->{try{downloadAudio(context);Scheduler.reschedule(context);}finally{downloading=false;updated();}});}
        @JavascriptInterface public void testAlarm(){try{if(!notifications())throw new IllegalStateException("Allow notifications first so you can stop the alarm.");Scheduler.test(MainActivity.this);message("Test scheduled in 15 seconds. Lock the screen to test background playback.");}catch(Exception e){message(e.getMessage());}}
        @JavascriptInterface public void toggleAlarms(){boolean enabled=Store.enabled(MainActivity.this);if(!enabled){if(!Scheduler.permitted(MainActivity.this)||!notifications()){message("Grant alarm and notification permissions first.");return;}if(!Store.audioReady(MainActivity.this)){message("Download the selected adhan first.");return;}for(String n:Store.NAMES)if(Store.next(MainActivity.this,n)<0){message("Download upcoming prayer times first.");return;}}
            Store.prefs(MainActivity.this).edit().putBoolean("enabled",!enabled).apply();Scheduler.reschedule(MainActivity.this);if(enabled)stopAdhan();updated();}
        @JavascriptInterface public String status(){JSONObject j=new JSONObject();try{String rule=Store.rule(MainActivity.this);String expiry=Store.cache(MainActivity.this).getString("expiry-"+rule,"not downloaded");boolean battery=getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());String text="Exact alarms: "+(Scheduler.permitted(MainActivity.this)?"allowed":"needs permission")+"\nNotifications: "+(notifications()?"allowed":"needs permission")+"\nBattery: "+(battery?"unrestricted":"optimization active")+"\nSelected adhan: "+(Store.audioReady(MainActivity.this)?"downloaded":"not downloaded")+"\nOffline times through: "+expiry;
            text+="\nFull-screen alarms: "+(Build.VERSION.SDK_INT<34||getSystemService(NotificationManager.class).canUseFullScreenIntent()?"allowed":"needs permission");JSONArray ready=new JSONArray();for(String voice:Store.VOICES)if(Store.audio(MainActivity.this,voice).length()>1024)ready.put(voice);j.put("voices",ready);j.put("downloading",downloading);j.put("downloadMessage",downloadMessage);
            String error=Store.prefs(MainActivity.this).getString("lastError","");if(!error.isEmpty())text+="\n"+error;if(!downloadMessage.isEmpty())text+="\n"+downloadMessage;long next=Long.MAX_VALUE;String name="";for(String n:Store.NAMES){long t=Store.next(MainActivity.this,n);if(!Store.mode(MainActivity.this,n).equals("silent")&&t>0&&t<next){next=t;name=n;}}
            j.put("message",text);j.put("enabled",Store.enabled(MainActivity.this));j.put("next",next==Long.MAX_VALUE?"No audible alarm is scheduled. Refresh offline data if expired.":"Next: "+name+" "+Instant.ofEpochMilli(next).atZone(Store.ZONE).format(DateTimeFormatter.ofPattern("dd MMM HH:mm")));}catch(Exception ignored){}return j.toString();}
        @JavascriptInterface public void exportHistory(){try{exportText=new JSONObject().put("app","Noor").put("history",new JSONObject(Store.prefs(MainActivity.this).getString("noor-history","{}"))).put("preferences",Store.config(MainActivity.this)).toString(2);runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"noor-prayer-history.json"),20));}catch(Exception e){message("Could not export history.");}}
        @JavascriptInterface public void downloadOffline(){synchronized(MainActivity.class){if(downloading)return;downloading=true;}final String rule=Store.rule(MainActivity.this);final Context context=getApplicationContext();worker.execute(()->{try{
            YearMonth first=YearMonth.now(Store.ZONE).minusMonths(1);
            for(int month=0;month<14;month++){YearMonth ym=first.plusMonths(month);downloadMessage="Downloading timetable "+(month+1)+" / 14...";
                String url="https://api.aladhan.com/v1/calendar/"+ym.getYear()+"/"+ym.getMonthValue()+"?latitude=59.437&longitude=24.7536&method=3&school=0&latitudeAdjustmentMethod="+rule+"&timezonestring=Europe%2FTallinn&iso8601=true";
                JSONObject response=new JSONObject(new String(download(url,3000000),StandardCharsets.UTF_8));JSONArray days=response.getJSONArray("data");if(days.length()!=ym.lengthOfMonth())throw new IOException("Incomplete calendar");SharedPreferences.Editor edit=Store.cache(context).edit();
                for(int d=0;d<days.length();d++){JSONObject data=days.getJSONObject(d);LocalDate date=LocalDate.parse(data.getJSONObject("date").getJSONObject("gregorian").getString("date"),DateTimeFormatter.ofPattern("dd-MM-yyyy"));for(String n:Store.NAMES)if(Store.time(data,n)<=0)throw new IOException("Invalid timetable");if(Store.time(data,"Sunrise")<=0)throw new IOException("Missing sunrise");edit.putString(rule+"|"+date,data.toString());}
                if(!edit.putString("expiry-"+rule,ym.atEndOfMonth().toString()).commit())throw new IOException("Cannot save timetable");
            }
            downloadAudio(context);Store.prefs(context).edit().remove("lastError").apply();Scheduler.reschedule(context);
        }catch(Exception e){downloadMessage="Download incomplete. Check your connection and retry. Existing saved data is preserved.";}finally{downloading=false;updated();}});}
    }
    private static void downloadAudio(Context context){int failed=0;for(String v:Store.VOICES){if(Store.audio(context,v).length()>1024)continue;downloadMessage="Downloading recording "+v+"...";try{byte[] audio=download(Store.audioUrl(v),25000000);if(audio.length<1024)throw new IOException("Empty audio");String header=new String(audio,0,Math.min(100,audio.length),StandardCharsets.US_ASCII).toLowerCase(java.util.Locale.ROOT);if(header.contains("<html")||header.contains("<!doctype"))throw new IOException("Not audio");File temp=new File(context.getFilesDir(),v+".tmp");try(FileOutputStream out=new FileOutputStream(temp)){out.write(audio);}java.nio.file.Files.move(temp.toPath(),Store.audio(context,v).toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){failed++;}}downloadMessage=failed==0?"Recordings ready. Enable alarms and run the 15-second test.":failed+" recording(s) could not download. Other recordings are ready; tap Download recordings to retry.";}
    private static byte[] download(String url,int max)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(20000);c.setReadTimeout(30000);try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Response too large");out.write(b,0,n);}return out.toByteArray();}}finally{c.disconnect();}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==21&&result==RESULT_OK&&data!=null){final Uri uri=data.getData();worker.execute(()->{try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>1000000)throw new IOException();out.write(b,0,n);}JSONObject backup=new JSONObject(out.toString("UTF-8"));if(!"Noor".equals(backup.optString("app")))throw new IOException();JSONObject incoming=backup.getJSONObject("history"),merged=new JSONObject(Store.prefs(this).getString("noor-history","{}"));java.util.Iterator<String> dates=incoming.keys();while(dates.hasNext()){String date=dates.next();LocalDate.parse(date);JSONObject values=incoming.getJSONObject(date),day=merged.optJSONObject(date);if(day==null)day=new JSONObject();for(String prayer:Store.NAMES)if(values.has(prayer)){Object value=values.get(prayer);if(!(value instanceof Boolean))throw new IOException();day.put(prayer,value);}merged.put(date,day);}if(merged.toString().length()>1000000)throw new IOException();Store.prefs(this).edit().putString("noor-history",merged.toString()).apply();message("Prayer history restored.");runOnUiThread(()->web.reload());}catch(Exception e){message("Could not import. Choose a Noor JSON history export.");}});return;}if(request==20&&result==RESULT_OK&&data!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();out.write(exportText.getBytes(StandardCharsets.UTF_8));message("History exported.");}catch(Exception e){message("Could not save export.");}}}
}
