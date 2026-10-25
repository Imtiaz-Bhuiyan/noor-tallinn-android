package ee.noor.prayer;

import android.content.Context;
import android.graphics.*;
import org.json.JSONObject;
import java.time.*;
import java.time.chrono.HijrahDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.util.*;

/** Native dot-matrix drawing; rendered at each advertised widget size, never a stretched screenshot. */
final class DotWidget {
    private static final int WHITE=0xfff5f5f5,RED=0xffec1830,BG=0xff1c1c1c;
    private static final Map<Character,String[]> FONT=new HashMap<>();
    private static final String GLYPHS="A:01110/10001/10001/11111/10001/10001/10001;B:11110/10001/10001/11110/10001/10001/11110;C:01111/10000/10000/10000/10000/10000/01111;D:11110/10001/10001/10001/10001/10001/11110;E:11111/10000/10000/11110/10000/10000/11111;F:11111/10000/10000/11110/10000/10000/10000;G:01111/10000/10000/10111/10001/10001/01111;H:10001/10001/10001/11111/10001/10001/10001;I:11111/00100/00100/00100/00100/00100/11111;J:00111/00010/00010/00010/10010/10010/01100;K:10001/10010/10100/11000/10100/10010/10001;L:10000/10000/10000/10000/10000/10000/11111;M:10001/11011/10101/10101/10001/10001/10001;N:10001/11001/10101/10011/10001/10001/10001;O:01110/10001/10001/10001/10001/10001/01110;P:11110/10001/10001/11110/10000/10000/10000;Q:01110/10001/10001/10001/10101/10010/01101;R:11110/10001/10001/11110/10100/10010/10001;S:01111/10000/10000/01110/00001/00001/11110;T:11111/00100/00100/00100/00100/00100/00100;U:10001/10001/10001/10001/10001/10001/01110;V:10001/10001/10001/10001/10001/01010/00100;W:10001/10001/10001/10101/10101/10101/01010;X:10001/10001/01010/00100/01010/10001/10001;Y:10001/10001/01010/00100/00100/00100/00100;Z:11111/00001/00010/00100/01000/10000/11111;0:01110/10001/10011/10101/11001/10001/01110;1:00100/01100/00100/00100/00100/00100/01110;2:01110/10001/00001/00010/00100/01000/11111;3:11110/00001/00001/01110/00001/00001/11110;4:00010/00110/01010/10010/11111/00010/00010;5:11111/10000/10000/11110/00001/00001/11110;6:01110/10000/10000/11110/10001/10001/01110;7:11111/00001/00010/00100/01000/01000/01000;8:01110/10001/10001/01110/10001/10001/01110;9:01110/10001/10001/01111/00001/00001/01110;::00000/00100/00100/00000/00100/00100/00000;-:00000/00000/00000/11111/00000/00000/00000;,:00000/00000/00000/00000/00000/00100/01000;.:00000/00000/00000/00000/00000/00110/00110; :00000/00000/00000/00000/00000/00000/00000";
    static {for(String glyph:GLYPHS.split(";"))FONT.put(glyph.charAt(0),glyph.substring(2).split("/"));}
    static void text(Canvas canvas,String value,float x,float y,float available,float cell,int color){
        value=value.toUpperCase(Locale.ENGLISH);cell=Math.min(cell,available/Math.max(1,value.length()*6-1));Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);
        for(int n=0;n<value.length();n++){String[] glyph=FONT.getOrDefault(value.charAt(n),FONT.get(' '));for(int row=0;row<7;row++)for(int col=0;col<5;col++)if(glyph[row].charAt(col)=='1')canvas.drawCircle(x+(n*6+col)*cell+cell/2,y+row*cell+cell/2,cell*.34f,p);}
    }
    static String clock(long at){return at>0?Instant.ofEpochMilli(at).atZone(Store.ZONE).format(DateTimeFormatter.ofPattern("HH:mm",Locale.ENGLISH)):"--:--";}
    static String hijri(Context c,LocalDate date){
        JSONObject data=Store.day(c,date,Store.rule(c));JSONObject d=data.optJSONObject("date"),h=d==null?null:d.optJSONObject("hijri");
        if(h!=null){JSONObject m=h.optJSONObject("month");String month=m==null?"":m.optString("en","");if(!month.isEmpty())return h.optString("day","")+" "+month+" "+h.optString("year","");}
        try{HijrahDate hdate=HijrahDate.from(date);String[] months={"MUHARRAM","SAFAR","RABI I","RABI II","JUMADA I","JUMADA II","RAJAB","SHABAN","RAMADAN","SHAWWAL","DHUL QADAH","DHUL HIJJAH"};return hdate.get(ChronoField.DAY_OF_MONTH)+" "+months[hdate.get(ChronoField.MONTH_OF_YEAR)-1]+" "+hdate.get(ChronoField.YEAR);}catch(RuntimeException e){return "";}
    }
    static Bitmap render(Context c,Waqt current,float width,float height){
        int pixelsW=Math.max(1,Math.min(1400,Math.round(width*2))),pixelsH=Math.max(1,Math.min(700,Math.round(height*2)));Bitmap image=Bitmap.createBitmap(pixelsW,pixelsH,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);Paint paint=new Paint(3);paint.setColor(BG);float corner=Math.min(pixelsH*.13f,width*2*.065f);canvas.drawRoundRect(0,0,pixelsW,pixelsH,corner,corner,paint);
        long now=System.currentTimeMillis(),next=Long.MAX_VALUE;String name="OPEN NOOR";for(String prayer:Store.NAMES){long time=Store.next(c,prayer);if(time>0&&time<next){next=time;name=prayer;}}
        long minutes=next==Long.MAX_VALUE?0:Math.max(0,(next-now+59999)/60000);String remaining=next==Long.MAX_VALUE?"DOWNLOAD TIMES":minutes/60+"H "+minutes%60+"M REMAINING";
        if(width<260||height<130){
            float scale=Math.min(pixelsW/334f,pixelsH/134f);canvas.translate((pixelsW-334*scale)/2,(pixelsH-134*scale)/2);canvas.scale(scale,scale);
            text(canvas,"TALLINN",18,15,130,2,WHITE);text(canvas,"NEXT PRAYER",18,42,165,2,WHITE);text(canvas,name,18,65,165,3.3f,RED);text(canvas,next==Long.MAX_VALUE?"--:--":clock(next),196,65,120,3.5f,RED);text(canvas,remaining,18,106,298,2,WHITE);return image;
        }
        float scale=Math.min(pixelsW/668f,pixelsH/334f);canvas.translate((pixelsW-668*scale)/2,(pixelsH-334*scale)/2);canvas.scale(scale,scale);
        LocalDate date=LocalDate.now(Store.ZONE);text(canvas,"TALLINN",32,45,125,2.6f,WHITE);String heading=date.format(DateTimeFormatter.ofPattern("MMM d, yyyy",Locale.ENGLISH))+" "+hijri(c,date);text(canvas,heading,168,45,410,2.6f,WHITE);
        paint.setColor(WHITE);for(int row=0;row<3;row++)for(int col=0;col<3;col++)canvas.drawCircle(601+10*col,44+10*row,2.6f,paint);
        paint.setColor(0xff606060);paint.setStrokeWidth(2);canvas.drawLine(333,98,333,301,paint);
        text(canvas,"NEXT PRAYER",33,110,267,3.6f,WHITE);text(canvas,name,33,161,270,4.8f,RED);text(canvas,next==Long.MAX_VALUE?"--:--":clock(next),33,217,270,4.8f,RED);text(canvas,remaining,33,271,276,2.8f,WHITE);
        JSONObject today=Store.day(c,date,Store.rule(c));for(int i=0;i<6;i++){String prayer=i<5?Store.NAMES[i]:"MIDNIGHT";long at=Store.time(today,i<5?prayer:"Midnight");boolean active=i<5&&current!=null&&current.name.equals(prayer);int color=active?RED:WHITE;float y=106+i*34;
            text(canvas,prayer,358,y,184,2.65f,color);text(canvas,clock(at),565,y,72,2.65f,color);if(active){paint.setColor(WHITE);canvas.drawCircle(346,y+9,3.7f,paint);}}
        return image;
    }
}
