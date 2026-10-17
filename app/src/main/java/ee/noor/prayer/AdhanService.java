package ee.noor.prayer;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.os.*;

public class AdhanService extends Service {
    private MediaPlayer player;
    private AudioManager manager;
    private AudioFocusRequest focus;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable timeout=()->stopSelf();
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i==null||"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        String prayer=i.getStringExtra("prayer");
        NotificationManager nm=getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel("adhan-playback","Adhan playback",NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null,null);nm.createNotificationChannel(channel);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,AdhanService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification notification=new Notification.Builder(this,"adhan-playback").setSmallIcon(ee.noor.prayer.R.drawable.ic_noor).setContentTitle(prayer+" adhan").setContentText("Tap Stop to silence the adhan").setContentIntent(open).setCategory(Notification.CATEGORY_ALARM).setOngoing(true).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Stop",stop).build()).build();
        if(Build.VERSION.SDK_INT>=29)startForeground(7,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(7,notification);
        release();
        try{
            AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            manager=getSystemService(AudioManager.class);
            focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).setOnAudioFocusChangeListener(change->{if(change<0)stopSelf();}).build();
            if(manager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){throw new IllegalStateException("Audio focus unavailable");}
            player=new MediaPlayer();player.setAudioAttributes(attributes);player.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
            String voice=i.hasExtra("voice")?i.getStringExtra("voice"):Store.voice(this);
            player.setDataSource(Store.audio(this,voice).getAbsolutePath());float volume=i.hasExtra("volume")?i.getFloatExtra("volume",.7f):(Store.mode(this,prayer).equals("quiet")?.2f:1f);player.setVolume(volume,volume);
            player.setOnCompletionListener(p->stopSelf());player.setOnErrorListener((p,w,e)->{Store.prefs(this).edit().putString("lastError","Adhan playback failed. Redownload audio and test again.").apply();stopSelf();return true;});
            player.setOnPreparedListener(MediaPlayer::start);player.prepareAsync();handler.postDelayed(timeout,10*60*1000);
        }catch(Exception e){Store.prefs(this).edit().putString("lastError","Cannot play adhan. Check the audio download and device sound settings.").apply();stopSelf();}
        return START_NOT_STICKY;
    }
    private void release(){handler.removeCallbacks(timeout);if(player!=null){player.release();player=null;}if(manager!=null&&focus!=null){manager.abandonAudioFocusRequest(focus);focus=null;}}
    @Override public void onDestroy(){release();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
