package cn.cellfloat.monitor;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.content.SharedPreferences;

/** Quantize weighted hue on the import thread. Keep text bright on dark glass. */
final class PhotoTheme {
    final int theme,accent,card,opacity;
    PhotoTheme(Bitmap image){
        float[] hsv=new float[3],bins=new float[36];
        float light=0;
        int count=0,best=0;
        for(int y=0;y<image.getHeight();y+=Math.max(1,image.getHeight()/48)){
            for(int x=0;x<image.getWidth();x+=Math.max(1,image.getWidth()/48)){
                int rgb=image.getPixel(x,y);
                if(Color.alpha(rgb)<128)continue;
                Color.colorToHSV(rgb,hsv);
                int bin=(int)(hsv[0]/10)%36;
                bins[bin]+=hsv[1]*hsv[1]*hsv[2];
                if(bins[bin]>bins[best])best=bin;
                light+=hsv[2];count++;
            }
        }
        float hue=bins[best]<count*.003f||count==0?173:best*10+5;
        theme=hue<35||hue>=335?6:hue<100?5:hue<180?0:hue<245?4:3;
        accent=Color.HSVToColor(new float[]{hue,.34f,1});
        card=Color.HSVToColor(new float[]{hue,.62f,.19f});
        opacity=80-Math.round(30*light/Math.max(1,count));
    }
    int apply(SharedPreferences p,String id){
        p.edit().putInt("shared.theme",theme).putString("photoId",id).putInt("photoTheme",theme).putInt("photoAccent",accent)
            .putInt("photoCard",card).putInt("opacity",p.getInt("amount."+id,opacity)).putBoolean("skyCustom",false).apply();
        return theme;
    }
}
