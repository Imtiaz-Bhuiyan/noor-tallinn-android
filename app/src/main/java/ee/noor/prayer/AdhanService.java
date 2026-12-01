package ee.noor.prayer;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.media.session.*;
import android.database.ContentObserver;
import android.provider.Settings;
import android.os.*;
import android.view.KeyEvent;

public class AdhanService extends Service {
    static volatile boolean running=false;
    static volatile float appliedGain=0;
    private MediaPlayer player;
    private AudioManager manager;
    private AudioFocusRequest focus;
    private MediaSession session;
    private String activePrayer;
    private boolean preview,registered;
    private float requestedGain;
    private int alarmVolume,musicVolume;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable timeout=this::silence;
    private final SharedPreferences.OnSharedPreferenceChangeListener preferences=(p,key)->{if("noor-prefs".equals(key))handler.post(this::applyPolicy);};
    private final BroadcastReceiver controls=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){String action=i.getAction();if(AudioManager.RINGER_MODE_CHANGED_ACTION.equals(action)){applyPolicy();return;}if(preview)return;silence();}};
    private final ContentObserver volumeChanges=new ContentObserver(new Handler(Looper.getMainLooper())){@Override public void onChange(boolean self){if(preview||manager==null)return;int a=manager.getStreamVolume(AudioManager.STREAM_ALARM),m=manager.getStreamVolume(AudioManager.STREAM_MUSIC);if(a!=alarmVolume||m!=musicVolume)silence();}};
    @Override public void onCreate(){super.onCreate();Store.prefs(this).registerOnSharedPreferenceChangeListener(preferences);IntentFilter filter=new IntentFilter();filter.addAction(Intent.ACTION_SCREEN_OFF);filter.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);filter.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY);if(Build.VERSION.SDK_INT>=33)registerReceiver(controls,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(controls,filter);registered=true;getContentResolver().registerContentObserver(Settings.System.CONTENT_URI,true,volumeChanges);}
    @Override public IBinder onBind(Intent i){return null;}
    private void enterForeground(){NotificationManager nm=getSystemService(NotificationManager.class);NotificationChannel ch=new NotificationChannel("adhan-control","Adhan playback",NotificationManager.IMPORTANCE_LOW);ch.setSound(null,null);nm.createNotificationChannel(ch);Notification n=new Notification.Builder(this,"adhan-control").setSmallIcon(R.drawable.ic_noor).setContentTitle("Noor").setContentText("Preparing prayer audio").setOngoing(true).build();if(Build.VERSION.SDK_INT>=29)startForeground(7,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(7,n);}
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i==null||"STOP".equals(i.getAction())){enterForeground();silence();return START_NOT_STICKY;}
        String prayer=i.getStringExtra("prayer");if(prayer==null){enterForeground();silence();return START_NOT_STICKY;}
        boolean replacingPlayer=player!=null;
        release();activePrayer=prayer;preview="Preview".equals(prayer);requestedGain=preview?i.getFloatExtra("volume",.7f):0;
        float gain=AudioPolicy.gain(this,prayer,preview,requestedGain);
        if(gain<=0){enterForeground();silence();return START_NOT_STICKY;}
        running=true;Waqt window=Waqt.current(this);long end=window==null?0:window.end;
        NotificationManager nm=getSystemService(NotificationManager.class);
        String channelId=preview?"adhan-preview":"prayer-alarms-v4";
        NotificationChannel channel=new NotificationChannel(channelId,preview?"Adhan previews":"Prayer alarm popups",preview?NotificationManager.IMPORTANCE_LOW:NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null,null);channel.enableVibration(false);nm.createNotificationChannel(channel);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,AdhanService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Intent screen=new Intent(this,preview?MainActivity.class:AlarmActivity.class).putExtra("prayer",prayer).putExtra("end",end).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        Bundle options=null;if(Build.VERSION.SDK_INT>=35){ActivityOptions opts=ActivityOptions.makeBasic();opts.setPendingIntentCreatorBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);options=opts.toBundle();}
        PendingIntent open=PendingIntent.getActivity(this,preview?0:70,screen,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT,options);
        String detail=end>0?"Time remaining · until "+Waqt.clock(end):"Tap to view prayer alarm";
        Notification.Builder builder=new Notification.Builder(this,channelId).setSmallIcon(R.drawable.ic_noor).setContentTitle(prayer.toUpperCase(java.util.Locale.ROOT)).setContentText(preview?"Adhan preview":detail).setStyle(new Notification.BigTextStyle().bigText(detail+"\nTap Stop to silence the adhan")).setContentIntent(open).setDeleteIntent(stop).setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Stop adhan",stop).build());
        if(Build.VERSION.SDK_INT>=31)builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        if(!preview){builder.setFullScreenIntent(open,true);if(end>System.currentTimeMillis())builder.setWhen(end).setUsesChronometer(true).setChronometerCountDown(true);}
        // The first visible notification must already contain the full-screen intent.
        // Updating the old low-importance preparation notification can miss popup delivery.
        if(replacingPlayer&&!preview)stopForeground(STOP_FOREGROUND_REMOVE);
        if(Build.VERSION.SDK_INT>=29)startForeground(7,builder.build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(7,builder.build());
        try{
            AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            manager=getSystemService(AudioManager.class);alarmVolume=manager.getStreamVolume(AudioManager.STREAM_ALARM);musicVolume=manager.getStreamVolume(AudioManager.STREAM_MUSIC);
            focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).setOnAudioFocusChangeListener(change->{if(change<0)silence();}).build();
            if(manager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)throw new IllegalStateException("Audio focus unavailable");
            player=new MediaPlayer();player.setAudioAttributes(attributes);player.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
            String voice=preview&&i.hasExtra("voice")?i.getStringExtra("voice"):Store.voice(this);
            player.setDataSource(Store.audio(this,voice).getAbsolutePath());player.setVolume(gain,gain);appliedGain=gain;
            session=new MediaSession(this,"Noor adhan");session.setCallback(new MediaSession.Callback(){@Override public void onStop(){silence();}@Override public void onPause(){silence();}@Override public boolean onMediaButtonEvent(Intent event){KeyEvent key=event.getParcelableExtra(Intent.EXTRA_KEY_EVENT);if(key!=null&&key.getAction()==KeyEvent.ACTION_DOWN){silence();return true;}return super.onMediaButtonEvent(event);}},handler);
            session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_STOP|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE).setState(PlaybackState.STATE_PLAYING,0,1).build());
            if(preview)session.setPlaybackToLocal(attributes);else session.setPlaybackToRemote(new VolumeProvider(VolumeProvider.VOLUME_CONTROL_RELATIVE,100,100){@Override public void onAdjustVolume(int direction){if(direction!=AudioManager.ADJUST_SAME)handler.post(()->{setCurrentVolume(0);silence();});}});
            session.setActive(true);
            player.setOnCompletionListener(p->silence());player.setOnErrorListener((p,w,e)->{Store.prefs(this).edit().putString("lastError","Adhan playback failed. Redownload audio and test again.").apply();silence();return true;});
            player.setOnPreparedListener(prepared->{if(prepared!=player||!running)return;applyPolicy();if(player==prepared&&running)prepared.start();});player.prepareAsync();handler.postDelayed(timeout,10*60*1000);
        }catch(Exception e){Store.prefs(this).edit().putString("lastError","Cannot play adhan. Check the audio download and device sound settings.").apply();silence();}
        return START_NOT_STICKY;
    }
    private void applyPolicy(){if(activePrayer==null)return;float gain=AudioPolicy.gain(this,activePrayer,preview,requestedGain);if(gain<=0){silence();return;}if(player!=null){try{player.setVolume(gain,gain);appliedGain=gain;}catch(IllegalStateException e){silence();}}}
    private void silence(){running=false;release();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    private void release(){handler.removeCallbacks(timeout);appliedGain=0;if(player!=null){player.release();player=null;}if(session!=null){session.setActive(false);session.release();session=null;}if(manager!=null&&focus!=null){manager.abandonAudioFocusRequest(focus);focus=null;}}
    @Override public void onDestroy(){running=false;release();Store.prefs(this).unregisterOnSharedPreferenceChangeListener(preferences);if(registered)unregisterReceiver(controls);getContentResolver().unregisterContentObserver(volumeChanges);stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
