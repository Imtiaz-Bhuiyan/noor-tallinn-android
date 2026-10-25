package ee.noor.prayer;
import android.content.Context;
import android.media.AudioManager;
import java.util.Arrays;

final class AudioPolicy {
    static final float QUIET_GAIN=.04f;
    static String modePrayer(Context c,String prayer){
        if(!"Test".equals(prayer))return prayer;
        Waqt current=Waqt.current(c);
        if(current!=null&&Arrays.asList(Store.NAMES).contains(current.name))return current.name;
        long earliest=Long.MAX_VALUE;String next="Test";
        for(String name:Store.NAMES){long at=Store.next(c,name);if(at>0&&at<earliest){earliest=at;next=name;}}
        return next;
    }
    static float gain(Context c,String prayer,boolean preview,float requested){
        AudioManager audio=c.getSystemService(AudioManager.class);
        if(audio==null||audio.getRingerMode()!=AudioManager.RINGER_MODE_NORMAL)return 0;
        if(preview)return Float.isFinite(requested)?Math.max(0,Math.min(1,requested)):0;
        return switch(Store.mode(c,modePrayer(c,prayer))){case "loud"->1f;case "quiet"->QUIET_GAIN;default->0f;};
    }
}
