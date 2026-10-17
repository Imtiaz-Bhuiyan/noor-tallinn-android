package ee.noor.prayer;
import android.content.*;
public class RescheduleReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){Scheduler.reschedule(c);}
}
