package cn.cellfloat.monitor;

import android.graphics.*;

/** Each face is composed in a 100-unit viewport. Keep the centre clear for telemetry. */
final class OrbThemes {
    private static final Path[] strips=Ink.paths(new String[]{
        "M-2 80 L15 63 L25 77 L33 70 L54 85 L81 60 L102 79 L102 101 L-2 101 Z",
        "M0 88 L14 76 L30 85 L60 93 L78 76 L102 83 L102 102 L0 102 Z",
        "M-2 64 Q18 50 28 80 Q52 93 69 76 Q92 60 102 73 L102 103 L-2 103 Z",
        "M0 79 Q19 65 44 85 Q61 99 100 73 L100 101 L0 101 Z",
        "M0 24 Q13 25 23 11 Q51 -6 68 20 Q83 39 102 4 L102 0 L0 0 Z",
        "M0 62 Q18 76 25 68 Q40 94 57 81 Q69 66 86 69 Q98 76 100 78 L100 102 L0 102 Z",
        "M2 85 L18 60 L30 78 L48 93 L63 85 L85 64 L93 77 L105 60 L105 101 L2 101 Z",
        "M0 72 Q24 67 36 92 Q51 82 69 89 Q82 65 100 66 L100 105 L0 105 Z"
    });
    private static void stars(Canvas c,Paint p){
        p.setColor(0xd8ffffff);
        for(int i=0;i<9;i++)c.drawCircle(14+i*9,7+i*11%10,i%3==0?1.05f:.52f,p);
    }
    private static void petal(Canvas c,Paint p,float x,float y,float size,int color){
        c.save();c.translate(x,y);p.setColor(color);
        for(int i=0;i<5;i++){c.drawOval(-size*.4f,-size,size*.4f,0,p);c.rotate(72);}
        p.setColor(0xffffde91);c.drawCircle(0,0,size*.25f,p);c.restore();
    }
    private static void peak(Canvas c,Paint p,float x,float y,float scale){
        c.save();c.translate(x,y);c.scale(scale,scale);
        p.setColor(0xff103e39);p.setStrokeWidth(1.6f);c.drawLine(0,0,0,24,p);
        for(int i=0;i<4;i++){float bottom=6+4*i;c.drawLine(0,bottom-6,5+i,bottom,p);c.drawLine(0,bottom-6,-5-i,bottom,p);}c.restore();
    }
    static void paint(Canvas c,Paint p,int n,Path outline){
        if(n<4||n>=FloatSkin.COUNT)return;
        c.save();c.clipPath(outline);p.setStyle(Paint.Style.FILL);p.setShader(null);
        switch(n){
            case 4: // a moon and two ridges
                stars(c,p);p.setColor(0xffd0f4ff);c.drawCircle(63,10,5,p);
                p.setColor(0x805398c8);c.drawPath(strips[0],p);p.setColor(0xff0b2a50);c.drawPath(strips[1],p);
                p.setColor(0xffa7ecfb);p.setStrokeWidth(1.5f);c.drawLine(48,98,60,89,p);break;
            case 5:
                p.setColor(0xaaff9859);c.drawCircle(50,92,13,p);
                p.setColor(0xff542745);c.drawPath(strips[2],p);p.setColor(0xff201d44);c.drawPath(strips[3],p);
                p.setColor(0xffffe5ac);p.setStrokeWidth(1.3f);for(int i=0;i<3;i++)c.drawLine(37+i*3,89+i*3,63-i*3,89+i*3,p);break;
            case 6:
                p.setColor(0xff8fa3cb);p.setStrokeWidth(1.2f);c.drawLine(1,51,27,9,p);c.drawLine(10,36,10,17,p);
                petal(c,p,24,14,7,0xffff8caf);petal(c,p,12,29,6,0xfff47cab);petal(c,p,83,72,8,0xffff9ec1);petal(c,p,71,86,5,0xffde538e);break;
            case 7:
                p.setColor(0x706efcbd);c.drawPath(strips[4],p);p.setColor(0x806593fa);c.drawPath(strips[5],p);stars(c,p);
                p.setStrokeWidth(1.5f);for(int i=0;i<25;i++){p.setColor(FloatSkin.alpha(0x88ffe4,50+i%5*20));float y=5+(float)Math.sin(i*.29)*5;c.drawLine(3+i*4,y,3+i*4,y+6+i%8,p);}break;
            case 8:
                p.setColor(0x994aa885);c.drawPath(strips[6],p);peak(c,p,18,59,1.22f);peak(c,p,27,71,.85f);peak(c,p,82,55,1.33f);peak(c,p,74,69,.9f);
                p.setColor(0xfffff4b9);c.drawCircle(59,10,4,p);break;
            case 9:
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);p.setColor(0xbbbffffe);
                for(int i=0;i<3;i++)c.drawArc(-30,74+i*5,47,111+i*5,194,123,false,p);
                for(int i=0;i<3;i++)c.drawArc(37,75+i*5,133,116+i*5,217,110,false,p);
                c.drawCircle(70,13,3.2f,p);c.drawCircle(81,22,2.2f,p);break;
            case 10:
                c.save();c.rotate(-19,50,50);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);
                p.setColor(0x98ffbbf2);c.drawOval(3,9,97,91,p);p.setStyle(Paint.Style.FILL);p.setColor(0xffffd0fa);c.drawCircle(19,19,4,p);
                p.setColor(0xff9cb5ff);c.drawCircle(82,76,3,p);c.restore();stars(c,p);break;
            case 11:
                p.setStrokeWidth(1.9f);c.save();for(int i=0;i<48;i++){
                    p.setColor(i%6==0?0xffffe9a2:0xbff1ae5b);c.drawLine(50,5,50,i%6==0?13:8,p);c.rotate(7.5f,50,50);
                }c.restore();break;
            case 12:
                p.setColor(0x8ad6edf6);c.drawPath(strips[0],p);p.setColor(0x9a619ec7);c.drawPath(strips[1],p);
                p.setColor(0xffffffff);p.setStrokeWidth(1.7f);c.save();for(int i=0;i<3;i++){c.drawLine(22,12,22,30,p);c.rotate(60,22,21);}c.restore();break;
            case 13:
                p.setColor(0x9ace6383);c.drawPath(strips[7],p);p.setColor(0xffffbd8d);
                for(int i=0;i<13;i++){float x=9+i*7,y=74+(i*13)%21;if(x>20&&x<78)y=Math.max(85,y);c.drawRect(x,y,x+4,101,p);}
                p.setColor(0xff292042);for(int i=0;i<12;i++){float x=9+i*7,y=69+(i*17)%22;c.drawRect(x,y,x+6,101,p);}
                p.setColor(0xffffe7ba);for(int i=0;i<8;i++)c.drawCircle(22+i*8,88+i%3*2,1,p);stars(c,p);break;
        }
        c.restore();p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);
    }
}
