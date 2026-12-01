package ee.noor.prayer;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.webkit.WebView;
import android.content.res.Configuration;
import android.graphics.*;
import android.util.Base64;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;
import org.junit.runner.RunWith;
import org.json.*;
import java.io.*;
import java.time.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class NoorDeviceTest {
    private final Instrumentation inst=InstrumentationRegistry.getInstrumentation();
    private final Context context=inst.getTargetContext();
    private void seed() throws Exception {
        LocalDate d=LocalDate.now(Store.ZONE);long now=System.currentTimeMillis();JSONObject times=new JSONObject();String[] keys={"Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha"};long[] offsets={-600,600,1800,3600,5400,7200};
        for(int k=0;k<keys.length;k++)times.put(keys[k],Instant.ofEpochMilli(now+offsets[k]*1000).atZone(Store.ZONE).toOffsetDateTime().toString());
        JSONObject today=new JSONObject().put("timings",times);JSONObject prev=new JSONObject().put("timings",new JSONObject().put("Isha",Instant.ofEpochMilli(now-1800000).atZone(Store.ZONE).toOffsetDateTime().toString()));JSONObject next=new JSONObject().put("timings",new JSONObject().put("Fajr",Instant.ofEpochMilli(now+86400000).atZone(Store.ZONE).toOffsetDateTime().toString()));
        Store.cache(context).edit().putString("3|"+d,today.toString()).putString("3|"+d.minusDays(1),prev.toString()).putString("3|"+d.plusDays(1),next.toString()).putString("expiry-3",d.plusDays(1).toString()).commit();
        Store.prefs(context).edit().putString("noor-prefs","{\"voice\":\"a9\",\"latitude\":\"3\",\"restrictionSchool\":\"hanbali\"}").commit();
    }
    private String js(MainActivity activity,String script) throws Exception {CountDownLatch done=new CountDownLatch(1);String[] value={null};inst.runOnMainSync(()->((WebView)((ViewGroup)activity.findViewById(android.R.id.content)).getChildAt(0)).evaluateJavascript(script,v->{value[0]=v;done.countDown();}));assertTrue(done.await(10,TimeUnit.SECONDS));return value[0];}
    @Test public void pagesAndCountdown() throws Exception {
        seed();MainActivity a=(MainActivity)inst.startActivitySync(new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {long limit=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<limit&&!"true".equals(js(a,"Boolean(window.noorGoHome)")))Thread.sleep(250);
            assertEquals("true",js(a,"!document.querySelector('#page-home').hidden && document.querySelector('#page-settings').hidden && document.querySelector('#journey').closest('#page-home')!==null"));
            assertEquals("true",js(a,"document.querySelectorAll('.restriction-row').length===3 && !!document.querySelector('#restrictionLive')"));
            assertEquals("true",js(a,"document.querySelectorAll('.prayer-time-range time').length===10 && [...document.querySelectorAll('.prayer-time-range time')].every(t=>/\\d{1,2}:\\d{2} [AP]M/.test(t.textContent)) && document.querySelector('.prayer-row:last-child small').textContent==='next day'"));
            assertEquals("true",js(a,"document.querySelector('#prayerRows').scrollWidth<=document.querySelector('#prayerRows').clientWidth"));
            assertEquals("true",js(a,"!!document.querySelector('#countdown svg') && document.querySelector('#nextName').textContent==='Fajr' && getComputedStyle(document.body).backgroundColor==='rgb(16, 16, 16)'"));
            js(a,"document.querySelector('[data-prayer=Fajr]').click()");assertEquals("true",js(a,"JSON.parse(NoorAndroid.get('noor-history'))[today()].Fajr===history[today()].Fajr"));
            capturePage(a,"home-phone",true);
            js(a,"location.hash='adhan'");Thread.sleep(300);assertEquals("true",js(a,"!document.querySelector('#page-adhan').hidden && document.querySelector('#page-home').hidden && document.querySelectorAll('.voice').length===7"));
            js(a,"document.querySelector('#a1').click()");assertEquals("a1",Store.voice(context));js(a,"document.querySelector('#a9').click()");capturePage(a,"adhan-phone",false);
            js(a,"location.hash='alarms'");Thread.sleep(300);assertEquals("true",js(a,"!document.querySelector('#page-alarms').hidden && document.querySelectorAll('[data-mode]').length===5"));
            assertEquals("true",js(a,"document.querySelectorAll('[data-mode-value]').length===15"));js(a,"document.querySelector('[data-mode-prayer=Fajr][data-mode-value=quiet]').click()");assertEquals("quiet",Store.mode(context,"Fajr"));assertEquals("true",js(a,"document.querySelector('[data-alarm=Fajr]').textContent==='Quiet'"));capturePage(a,"alarms-phone",false);
            js(a,"location.hash='settings'");Thread.sleep(300);assertEquals("true",js(a,"!document.querySelector('#page-settings').hidden && !!document.querySelector('#pinWidget') && !!document.querySelector('#grantPopup')"));
            js(a,"document.querySelector('#restrictionSchool').value='maliki';document.querySelector('#restrictionSchool').dispatchEvent(new Event('change'))");assertEquals("true",js(a,"document.querySelectorAll('.restriction-row').length===2"));
            capturePage(a,"settings-phone",false);
            assertEquals("Fajr",Waqt.current(context).name);assertTrue(Waqt.current(context).percent()>40);
            inst.runOnMainSync(()->{View widget=View.inflate(context,R.layout.waqt_widget,null);assertNotNull(widget.findViewById(R.id.widget_face));});
            js(a,"location.hash='home'");Thread.sleep(250);WebView web=(WebView)((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);float density=context.getResources().getDisplayMetrics().density;inst.runOnMainSync(()->{ViewGroup.LayoutParams lp=web.getLayoutParams();lp.width=Math.round(1100*density);lp.height=Math.round(1450*density);web.setLayoutParams(lp);});Thread.sleep(700);assertEquals("true",js(a,"innerWidth>=1000 && document.documentElement.scrollWidth<=innerWidth+1 && getComputedStyle(document.querySelector('.dashboard')).gridTemplateColumns.split(' ').length===2"));capturePage(a,"home-tablet",false);
        } finally {inst.runOnMainSync(a::finish);}
    }
    @Test public void responsiveRemoteViewsAndCautionBoundaries() throws Exception {
        seed();JSONObject fixture=new JSONObject("{\"timings\":{\"Fajr\":\"2026-10-18T05:49:00+03:00\",\"Sunrise\":\"2026-10-18T08:07:00+03:00\",\"Dhuhr\":\"2026-10-18T13:11:00+03:00\",\"Asr\":\"2026-10-18T15:25:00+03:00\",\"Sunset\":\"2026-10-18T18:02:00+03:00\"}}");JSONObject prefs=new JSONObject();
        long rise=Store.time(fixture,"Sunrise");assertEquals("sunrise",Restrictions.active(fixture,prefs,new JSONObject(),rise).id);assertNull(Restrictions.active(fixture,prefs,new JSONObject(),rise+20*60000));assertEquals(3,Restrictions.windows(fixture,prefs).size());assertEquals(2,Restrictions.windows(fixture,new JSONObject().put("restrictionSchool","maliki")).size());
        long fajr=Store.time(fixture,"Fajr");assertNull(Restrictions.active(fixture,prefs,new JSONObject(),fajr+1000));assertEquals("after-fajr",Restrictions.active(fixture,prefs,new JSONObject().put("Fajr",true),fajr+1000).id);
        Bitmap preview=Bitmap.createBitmap(760,800,Bitmap.Config.ARGB_8888);Canvas board=new Canvas(preview);board.drawColor(0xff0c1210);Paint p=new Paint(3);p.setColor(Color.WHITE);p.setTextSize(16);board.drawText("Noor 0.6 · dot-matrix widget layouts (dp)",20,25,p);
        int[][] sizes={{130,64},{203,100},{330,165},{320,240},{650,325}};
        inst.runOnMainSync(()->{for(int i=0;i<sizes.length;i++){
            int width=sizes[i][0],height=sizes[i][1];Configuration cfg=new Configuration(context.getResources().getConfiguration());cfg.densityDpi=160;cfg.fontScale=1f;Context themed=new ContextThemeWrapper(context.createConfigurationContext(cfg),android.R.style.Theme_Material_NoActionBar);
            Waqt w=new Waqt("Isha","isha",System.currentTimeMillis()-3600000,System.currentTimeMillis()+21600000);RemoteViews views=WaqtWidget.views(themed,w,width,height);View widget=views.apply(themed,new FrameLayout(themed));widget.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));widget.layout(0,0,width,height);assertBounds(widget,0,0,width,height);
            int x=i==1?180:i==3?380:20,y=i<2?50:i<4?200:460;board.save();board.translate(x,y);widget.draw(board);board.restore();
        }
        Configuration cfg=new Configuration(context.getResources().getConfiguration());cfg.densityDpi=160;cfg.fontScale=1.3f;Context large=new ContextThemeWrapper(context.createConfigurationContext(cfg),android.R.style.Theme_Material_NoActionBar);for(int[] size:sizes){View widget=WaqtWidget.views(large,Waqt.current(context),size[0],size[1]).apply(large,new FrameLayout(large));widget.measure(View.MeasureSpec.makeMeasureSpec(size[0],View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(size[1],View.MeasureSpec.EXACTLY));widget.layout(0,0,size[0],size[1]);assertBounds(widget,0,0,size[0],size[1]);}
        });
        saveProof(preview,"widget-layouts");preview.recycle();
    }

    private void saveProof(Bitmap image,String name) throws Exception {File directory=context.getExternalFilesDir("ui-proof");assertNotNull(directory);assertTrue(directory.isDirectory()||directory.mkdirs());try(FileOutputStream out=new FileOutputStream(new File(directory,name+".png"))){image.compress(Bitmap.CompressFormat.PNG,100,out);}}
    private void capturePage(MainActivity a,String name,boolean emit) throws Exception {
        assertEquals("No page should overflow horizontally", "true", js(a,"document.documentElement.scrollWidth<=innerWidth+1"));
        Bitmap[] captured={null};inst.runOnMainSync(()->{WebView web=(WebView)((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);int width=Math.min(1200,web.getWidth());float scale=width/(float)web.getWidth();Bitmap image=Bitmap.createBitmap(width,Math.max(1,Math.round(web.getHeight()*scale)),Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);canvas.scale(scale,scale);web.draw(canvas);captured[0]=image;});
        saveProof(captured[0],name);
        if(emit){int width=360,height=Math.round(captured[0].getHeight()*width/(float)captured[0].getWidth());Bitmap small=Bitmap.createScaledBitmap(captured[0],width,height,true);ByteArrayOutputStream bytes=new ByteArrayOutputStream();small.compress(Bitmap.CompressFormat.PNG,100,bytes);String encoded=Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);int count=(encoded.length()+999)/1000;for(int i=0;i<count;i++){System.out.println("NOOR_UI_PREVIEW:"+i+":"+count+":"+encoded.substring(i*1000,Math.min(encoded.length(),(i+1)*1000)));Thread.sleep(20);}small.recycle();}
        captured[0].recycle();
    }

    private void assertBounds(View v,int x,int y,int width,int height){if(v.getVisibility()!=View.VISIBLE)return;if(v instanceof TextView){assertTrue("Text must fit widget horizontally",x+v.getWidth()<=width+1);assertTrue("Text must fit widget vertically",y+v.getHeight()<=height+1);}if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View child=g.getChildAt(i);assertBounds(child,x+child.getLeft(),y+child.getTop(),width,height);}}}
    private void shell(String command) throws Exception {try(ParcelFileDescriptor.AutoCloseInputStream out=new ParcelFileDescriptor.AutoCloseInputStream(inst.getUiAutomation().executeShellCommand(command))){byte[] buffer=new byte[1024];while(out.read(buffer)!=-1){}}}
    private AlarmActivity resumedAlarm(){AlarmActivity[] alarm={null};inst.runOnMainSync(()->{for(Activity activity:androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED))if(activity instanceof AlarmActivity)alarm[0]=(AlarmActivity)activity;});return alarm[0];}
    @Test public void backgroundAlarmAndStopScreen() throws Exception {
        seed();seedAudio();assertTrue(Scheduler.permitted(context));
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=34)assertTrue("Full-screen alarm access must be granted by test setup",manager.canUseFullScreenIntent());
        android.media.AudioManager audio=context.getSystemService(android.media.AudioManager.class);int original=audio.getRingerMode();audio.setRingerMode(android.media.AudioManager.RINGER_MODE_NORMAL);
        try {
            shell("input keyevent KEYCODE_SLEEP");long sleepLimit=System.currentTimeMillis()+5000;while(context.getSystemService(PowerManager.class).isInteractive()&&System.currentTimeMillis()<sleepLimit)Thread.sleep(100);
            assertFalse("Device must be asleep before the scheduled alarm",context.getSystemService(PowerManager.class).isInteractive());
            Scheduler.test(context);long deadline=System.currentTimeMillis()+30000;AlarmActivity alarm=null;
            while(System.currentTimeMillis()<deadline&&alarm==null){alarm=resumedAlarm();if(alarm==null)Thread.sleep(200);}
            assertNotNull("Android must open the scheduled full-screen alarm automatically; the test never starts AlarmActivity",alarm);
            assertTrue("Automatic popup must retain audio playback",AdhanService.running);
            Notification alert=null;for(android.service.notification.StatusBarNotification n:manager.getActiveNotifications())if(n.getId()==7)alert=n.getNotification();assertNotNull(alert);assertNotNull("Initial alarm notification must carry the full-screen intent",alert.fullScreenIntent);assertEquals("prayer-alarms-v4",alert.getChannelId());
            // Waking the display for the popup must not silence or close it.
            Thread.sleep(3200);assertNotNull("Popup remains available after the display wakes",resumedAlarm());assertTrue(AdhanService.running);
            AlarmActivity visible=alarm;inst.runOnMainSync(()->{View root=visible.findViewById(android.R.id.content);assertNotNull(findText(root,"Test"));Button stop=(Button)findText(root,"Stop adhan");assertNotNull(stop);stop.performClick();});waitStopped();
        } finally {
            PendingIntent pending=PendingIntent.getBroadcast(context,99,new Intent(context,AlarmReceiver.class).setAction("ee.noor.TEST"),PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);if(pending!=null)context.getSystemService(AlarmManager.class).cancel(pending);
            context.stopService(new Intent(context,AdhanService.class));shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");audio.setRingerMode(original);
        }
    }
    private View findText(View v,String text){if(v instanceof TextView&&text.contentEquals(((TextView)v).getText()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int k=0;k<g.getChildCount();k++){View found=findText(g.getChildAt(k),text);if(found!=null)return found;}}return null;}
    @Test public void silentPrayerStillNotifiesWithoutAudio() throws Exception {
        seed();assertTrue(Scheduler.permitted(context));
        context.stopService(new Intent(context,AdhanService.class));
        long stopped=System.currentTimeMillis()+5000;while(AdhanService.running&&System.currentTimeMillis()<stopped)Thread.sleep(100);
        assertFalse(AdhanService.running);
        File audio=Store.audio(context,"a9");if(audio.exists())assertTrue(audio.delete());
        Store.prefs(context).edit().putBoolean("enabled",true).putString("noor-prefs","{\"voice\":\"a9\",\"latitude\":\"3\",\"alarms\":{\"Fajr\":\"silent\",\"Dhuhr\":\"silent\",\"Asr\":\"silent\",\"Maghrib\":\"silent\",\"Isha\":\"silent\"}}").commit();
        NotificationManager manager=context.getSystemService(NotificationManager.class);manager.cancel(PrayerNotifications.id("Fajr"));
        try {
            Scheduler.reschedule(context);
            assertNotNull("Silent mode without audio must keep upcoming alarms",context.getSystemService(AlarmManager.class).getNextAlarmClock());
            long at=System.currentTimeMillis()+1500;
            PendingIntent event=PendingIntent.getBroadcast(context,111,new Intent(context,AlarmReceiver.class).setAction("ee.noor.TEST_SILENT").putExtra("prayer","Fajr").putExtra("at",at),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            context.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,event);
            long deadline=System.currentTimeMillis()+12000;Notification reminder=null;
            while(System.currentTimeMillis()<deadline&&reminder==null){for(android.service.notification.StatusBarNotification n:manager.getActiveNotifications())if(n.getId()==PrayerNotifications.id("Fajr"))reminder=n.getNotification();if(reminder==null)Thread.sleep(200);}
            assertNotNull("Muted prayer must post its start notification",reminder);
            assertEquals("Fajr has started",reminder.extras.getString(Notification.EXTRA_TITLE));
            assertTrue(reminder.extras.getString(Notification.EXTRA_TEXT).contains("timetable interval"));
            assertNull(manager.getNotificationChannel(PrayerNotifications.CHANNEL).getSound());
            assertFalse("Silent prayer must not start adhan playback",AdhanService.running);
        } finally {Store.prefs(context).edit().putBoolean("enabled",false).commit();Scheduler.reschedule(context);manager.cancel(PrayerNotifications.id("Fajr"));}
    }

    private void seedAudio() throws Exception {
        // A 30-second local WAV fixture exercises native offline media playback.
        int samples=8000*30;try(DataOutputStream out=new DataOutputStream(new FileOutputStream(Store.audio(context,"a9")))){out.writeBytes("RIFF");le32(out,36+samples*2);out.writeBytes("WAVEfmt ");le32(out,16);le16(out,1);le16(out,1);le32(out,8000);le32(out,16000);le16(out,2);le16(out,16);out.writeBytes("data");le32(out,samples*2);for(int n=0;n<samples;n++)le16(out,(int)(Math.sin(n*2*Math.PI*440/8000)*100));}

    }
    private void waitStopped() throws Exception {long until=System.currentTimeMillis()+5000;while(AdhanService.running&&System.currentTimeMillis()<until)Thread.sleep(100);assertFalse("Playback must be silenced",AdhanService.running);Thread.sleep(150);}
    private void waitGain(float expected) throws Exception {long until=System.currentTimeMillis()+5000;while(System.currentTimeMillis()<until&&Math.abs(AdhanService.appliedGain-expected)>.001f)Thread.sleep(100);assertTrue("Playback must be running",AdhanService.running);assertEquals(expected,AdhanService.appliedGain,.001f);}
    private void soundPrefs(String mode) throws Exception {JSONObject prefs=Store.config(context);prefs.put("alarms",new JSONObject().put("Fajr",mode));Store.prefs(context).edit().putString("noor-prefs",prefs.toString()).commit();}
    @Test public void quietAndVibratePoliciesApplyDuringPlayback() throws Exception {
        seed();seedAudio();android.media.AudioManager audio=context.getSystemService(android.media.AudioManager.class);int original=audio.getRingerMode();audio.setRingerMode(android.media.AudioManager.RINGER_MODE_NORMAL);
        MainActivity main=(MainActivity)inst.startActivitySync(new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            soundPrefs("loud");context.startForegroundService(new Intent(context,AdhanService.class).putExtra("prayer","Fajr"));waitGain(1f);
            soundPrefs("quiet");waitGain(AudioPolicy.QUIET_GAIN);
            // Stray volume extras must never override a scheduled prayer's preference.
            context.startForegroundService(new Intent(context,AdhanService.class).putExtra("prayer","Fajr").putExtra("volume",1f));waitGain(AudioPolicy.QUIET_GAIN);
            assertEquals(AudioPolicy.QUIET_GAIN,AudioPolicy.gain(context,"Test",false,1f),.001f);
            soundPrefs("quite");waitGain(AudioPolicy.QUIET_GAIN);
            audio.setRingerMode(android.media.AudioManager.RINGER_MODE_VIBRATE);waitStopped();
            assertEquals(0f,AudioPolicy.gain(context,"Fajr",false,1f),0f);
            context.startForegroundService(new Intent(context,AdhanService.class).putExtra("prayer","Fajr"));Thread.sleep(600);assertFalse("Vibrate must reject new audio",AdhanService.running);
            soundPrefs("silent");assertEquals(0f,AudioPolicy.gain(context,"Fajr",false,1f),0f);
        } finally {context.stopService(new Intent(context,AdhanService.class));audio.setRingerMode(original);inst.runOnMainSync(main::finish);}
    }
    @Test public void hardwareButtonsAndDismissalStopPlayback() throws Exception {
        seed();seedAudio();android.media.AudioManager audio=context.getSystemService(android.media.AudioManager.class);int original=audio.getRingerMode();audio.setRingerMode(android.media.AudioManager.RINGER_MODE_NORMAL);
        MainActivity main=(MainActivity)inst.startActivitySync(new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            context.startForegroundService(new Intent(context,AdhanService.class).putExtra("prayer","Fajr"));waitGain(1f);
            AlarmActivity alarm=(AlarmActivity)inst.startActivitySync(new Intent(context,AlarmActivity.class).putExtra("prayer","Fajr").putExtra("end",Waqt.current(context).end).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            inst.runOnMainSync(()->alarm.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_VOLUME_DOWN)));waitStopped();
            context.startForegroundService(new Intent(context,AdhanService.class).putExtra("prayer","Fajr"));waitGain(1f);
            AlarmActivity again=(AlarmActivity)inst.startActivitySync(new Intent(context,AlarmActivity.class).putExtra("prayer","Fajr").putExtra("end",Waqt.current(context).end).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            inst.runOnMainSync(again::onBackPressed);waitStopped();
            inst.runOnMainSync(()->main.startActivity(new Intent(context,MainActivity.class)));
            context.startForegroundService(new Intent(context,AdhanService.class).putExtra("prayer","Fajr"));waitGain(1f);
            // Exercise the service's media-session volume handling with no alarm screen.
            inst.sendKeyDownUpSync(KeyEvent.KEYCODE_VOLUME_DOWN);waitStopped();
            context.startForegroundService(new Intent(context,AdhanService.class).putExtra("prayer","Fajr"));waitGain(1f);
            try(android.os.ParcelFileDescriptor fd=inst.getUiAutomation().executeShellCommand("input keyevent KEYCODE_SLEEP")){Thread.sleep(600);}
            waitStopped();
        } finally {try(android.os.ParcelFileDescriptor fd=inst.getUiAutomation().executeShellCommand("input keyevent KEYCODE_WAKEUP")){Thread.sleep(300);}context.stopService(new Intent(context,AdhanService.class));audio.setRingerMode(original);inst.runOnMainSync(main::finish);}
    }

    private void le16(DataOutputStream o,int v)throws IOException{o.write(v&255);o.write(v>>8&255);}private void le32(DataOutputStream o,int v)throws IOException{le16(o,v);le16(o,v>>16);}
}
