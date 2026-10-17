package ee.noor.prayer;

import android.graphics.*;

final class WaqtArt {
    static int[] colors(String theme) {
        switch(theme) {
            case "fajr": return new int[]{0xff24334f,0xff805568,0xffdc9d6c};
            case "dhuhr": case "daylight": return new int[]{0xff164663,0xff547d8a,0xffa5bb9a};
            case "asr": return new int[]{0xff3b595c,0xff8e8661,0xffd1a46c};
            case "maghrib": return new int[]{0xff322b50,0xff955861,0xffda936a};
            default: return new int[]{0xff10182c,0xff202d4b,0xff3d4a64};
        }
    }
    static Bitmap bitmap(String theme) {
        Bitmap b=Bitmap.createBitmap(600,300,Bitmap.Config.ARGB_8888); Canvas c=new Canvas(b);c.scale(.6f,.6f); Paint p=new Paint(3);
        p.setShader(new LinearGradient(0,0,800,500,colors(theme),null,Shader.TileMode.CLAMP));
        c.drawRoundRect(0,0,1000,500,36,36,p); p.setShader(null);
        c.save(); Path clip=new Path();clip.addRoundRect(new RectF(0,0,1000,500),36,36,Path.Direction.CW);c.clipPath(clip);
        p.setColor(0xffefe6ba);float y=theme.equals("fajr")||theme.equals("maghrib")?385:theme.equals("asr")?220:100;
        c.drawCircle(845,y,42,p);
        if(theme.equals("isha")){p.setColor(0xff202d4b);c.drawCircle(864,y-15,42,p);p.setColor(0xffeef0d9);for(int i=0;i<14;i++)c.drawCircle(50+(i*137)%900,25+(i*47)%280,1.8f,p);}
        p.setColor(0xff31483e);Path hill=new Path();hill.moveTo(0,425);hill.cubicTo(300,300,700,500,1000,350);hill.lineTo(1000,500);hill.lineTo(0,500);c.drawPath(hill,p);
        p.setColor(0xff1a3029);hill.reset();hill.moveTo(0,465);hill.cubicTo(300,380,600,440,1000,420);hill.lineTo(1000,500);hill.lineTo(0,500);c.drawPath(hill,p);c.restore();return b;
    }
}
