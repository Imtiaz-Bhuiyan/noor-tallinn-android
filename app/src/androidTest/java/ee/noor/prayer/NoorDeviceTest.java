package ee.noor.prayer;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.webkit.WebView;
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
        Store.prefs(context).edit().putString("noor-prefs","{\"voice\":\"a9\",\"latitude\":\"3\"}").commit();
    }
    private String js(MainActivity activity,String script) throws Exception {CountDownLatch done=new CountDownLatch(1);String[] value={null};inst.runOnMainSync(()->((WebView)((ViewGroup)activity.findViewById(android.R.id.content)).getChildAt(0)).evaluateJavascript(script,v->{value[0]=v;done.countDown();}));assertTrue(done.await(10,TimeUnit.SECONDS));return value[0];}
    @Test public void pagesAndCountdown() throws Exception {
        seed();MainActivity a=(MainActivity)inst.startActivitySync(new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {long limit=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<limit&&!"true".equals(js(a,"Boolean(window.noorGoHome)")))Thread.sleep(250);
            assertEquals("true",js(a,"!document.querySelector('#page-home').hidden && document.querySelector('#page-settings').hidden && document.querySelector('#journey').closest('#page-home')!==null"));
            js(a,"location.hash='adhan'");Thread.sleep(300);assertEquals("true",js(a,"!document.querySelector('#page-adhan').hidden && document.querySelector('#page-home').hidden && document.querySelectorAll('.voice').length===7"));
            js(a,"location.hash='alarms'");Thread.sleep(300);assertEquals("true",js(a,"!document.querySelector('#page-alarms').hidden && document.querySelectorAll('[data-mode]').length===5"));
            js(a,"location.hash='settings'");Thread.sleep(300);assertEquals("true",js(a,"!document.querySelector('#page-settings').hidden && !!document.querySelector('#pinWidget') && !!document.querySelector('#grantPopup')"));
            assertEquals("Fajr",Waqt.current(context).name);assertTrue(Waqt.current(context).percent()>40);
            inst.runOnMainSync(()->{View widget=View.inflate(context,R.layout.waqt_widget,null);assertNotNull(widget.findViewById(R.id.widget_timer));assertNotNull(widget.findViewById(R.id.widget_progress));});
        } finally {inst.runOnMainSync(a::finish);}
    }
    @Test public void backgroundAlarmAndStopScreen() throws Exception {
        seed();assertTrue(Scheduler.permitted(context));
        // A 30-second local WAV fixture exercises native offline media playback.
        int samples=8000*30;try(DataOutputStream out=new DataOutputStream(new FileOutputStream(Store.audio(context,"a9")))){out.writeBytes("RIFF");le32(out,36+samples*2);out.writeBytes("WAVEfmt ");le32(out,16);le16(out,1);le16(out,1);le32(out,8000);le32(out,16000);le16(out,2);le16(out,16);out.writeBytes("data");le32(out,samples*2);for(int n=0;n<samples;n++)le16(out,(int)(Math.sin(n*2*Math.PI*440/8000)*100));}
        Scheduler.test(context);long deadline=System.currentTimeMillis()+22000;while(!AdhanService.running&&System.currentTimeMillis()<deadline)Thread.sleep(250);assertTrue("Exact background alarm must start media service",AdhanService.running);
        AlarmActivity a=(AlarmActivity)inst.startActivitySync(new Intent(context,AlarmActivity.class).putExtra("prayer","Fajr").putExtra("end",Waqt.current(context).end).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        inst.runOnMainSync(()->{View root=a.findViewById(android.R.id.content);assertNotNull(findText(root,"Fajr"));Button stop=(Button)findText(root,"Stop adhan");assertNotNull(stop);stop.performClick();});
        long stopDeadline=System.currentTimeMillis()+5000;while(AdhanService.running&&System.currentTimeMillis()<stopDeadline)Thread.sleep(100);assertFalse("Stop action must release the service",AdhanService.running);
    }
    private View findText(View v,String text){if(v instanceof TextView&&text.contentEquals(((TextView)v).getText()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int k=0;k<g.getChildCount();k++){View found=findText(g.getChildAt(k),text);if(found!=null)return found;}}return null;}
    private void le16(DataOutputStream o,int v)throws IOException{o.write(v&255);o.write(v>>8&255);}private void le32(DataOutputStream o,int v)throws IOException{le16(o,v);le16(o,v>>16);}
}
