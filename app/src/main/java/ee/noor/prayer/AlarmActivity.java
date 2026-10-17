package ee.noor.prayer;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;

public class AlarmActivity extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView timer,detail; private long end; private String prayer;
    private final Runnable ticker=new Runnable(){public void run(){if(!AdhanService.running){finish();return;}timer.setText(end>0?Waqt.remaining(end):"Time to reconnect");handler.postDelayed(this,1000);}};
    private final BroadcastReceiver stopped=new BroadcastReceiver(){public void onReceive(Context c,Intent i){finish();}};
    @Override public void onCreate(Bundle state){super.onCreate(state);
        if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(stopped,new IntentFilter("ee.noor.ADHAN_STOPPED"),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(stopped,new IntentFilter("ee.noor.ADHAN_STOPPED"));
        show(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);show(i);}
    private void show(Intent i){
        prayer=i.getStringExtra("prayer");if(prayer==null)prayer="Prayer";end=i.getLongExtra("end",0);Waqt w=Waqt.current(this);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(28),dp(48),dp(28),dp(48));root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,WaqtArt.colors(w==null?"isha":w.theme)));
        root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(28)+insets.getSystemWindowInsetLeft(),dp(48)+insets.getSystemWindowInsetTop(),dp(28)+insets.getSystemWindowInsetRight(),dp(48)+insets.getSystemWindowInsetBottom());return insets;});
        root.addView(text("NOOR · TALLINN",12,false));root.addView(text(prayer.equals("Test")?"TEST ALARM":"IT'S TIME TO PRAY",14,false));root.addView(text(prayer,58,true));
        timer=text("",44,false);root.addView(timer);detail=text(end>0?"Remaining · until "+Waqt.clock(end):"Pause. Breathe. Return.",15,false);root.addView(detail);
        Button stop=new Button(this);stop.setText("Stop adhan");stop.setTextSize(20);stop.setTextColor(Color.rgb(27,42,31));GradientDrawable bg=new GradientDrawable();bg.setColor(0xffd1e7a8);bg.setCornerRadius(dp(20));stop.setBackground(bg);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(260),dp(66));p.topMargin=dp(36);root.addView(stop,p);stop.setOnClickListener(v->{stopService(new Intent(this,AdhanService.class));finish();});
        TextView open=text("Open Noor",15,false);root.addView(open);open.setOnClickListener(v->{startActivity(new Intent(this,MainActivity.class));finish();});ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);handler.removeCallbacks(ticker);handler.post(ticker);
    }
    private TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(10),0,dp(10));t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override protected void onDestroy(){handler.removeCallbacks(ticker);unregisterReceiver(stopped);super.onDestroy();}
}
