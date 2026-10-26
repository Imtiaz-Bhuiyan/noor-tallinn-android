package ee.noor.prayer;
import android.content.Context;
import android.graphics.Canvas;
import android.widget.TextView;
import java.util.Locale;

/** TextView semantics are retained for accessibility and alarm controls. */
final class DotTextView extends TextView {
    DotTextView(Context context){super(context);}
    @Override protected void onDraw(Canvas canvas){
        String text=getText().toString().toUpperCase(Locale.ENGLISH);
        float available=Math.max(1,getWidth()-getPaddingLeft()-getPaddingRight());
        float cell=Math.min(getTextSize()/7,available/Math.max(1,text.length()*6-1));
        float x=getPaddingLeft()+(available-Math.max(1,text.length()*6-1)*cell)/2;
        DotWidget.text(canvas,text,x,(getHeight()-7*cell)/2,available,cell,getCurrentTextColor());
    }
}
