package cn.cellfloat.monitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Shared, scrollable controls for the permissions and navigation dialogs. */
final class RideSheet {
    final Activity host;
    final int surface,ink,muted,accent,divider;
    final boolean narrow;
    final LinearLayout body;
    final ScrollView scroll;
    RideSheet(Activity a,boolean dark){
        host=a;
        surface=dark?0xff112236:0xfff7faff;
        ink=dark?0xffeff8ff:0xff132e3b;
        muted=dark?0xffb3c6d8:0xff495e72;
        accent=dark?0xff86edcf:0xff006656;
        divider=dark?0x304e899f:0x22315369;
        android.content.res.Configuration c=a.getResources().getConfiguration();
        narrow=c.fontScale>1.2f||c.screenWidthDp<350;
        scroll=new ScrollView(a);scroll.setBackgroundColor(surface);
        body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),0,dp(18),dp(14));scroll.addView(body);
    }
    int dp(int n){return Math.round(host.getResources().getDisplayMetrics().density*n);}
    TextView text(String s,int color,int size,boolean bold){
        TextView v=new TextView(host);v.setText(s);v.setTextColor(color);v.setTextSize(size);
        if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setLineSpacing(dp(2),1);return v;
    }
    void section(String title){
        TextView v=text(title,accent,15,true);v.setPadding(0,dp(16),0,dp(4));
        if(Build.VERSION.SDK_INT>=28)v.setAccessibilityHeading(true);
        body.addView(v,-1,-2);
    }
    void note(LinearLayout parent,String message){
        TextView v=text(message,muted,14,false);v.setPadding(0,dp(4),0,dp(8));parent.addView(v,-1,-2);
    }
    RippleDrawable background(int color){
        GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(dp(12));
        return new RippleDrawable(ColorStateList.valueOf((accent&0xffffff)|0x33000000),shape,null);
    }
    Button action(String title,boolean primary,View.OnClickListener click){
        Button b=new Button(host);b.setAllCaps(false);b.setText(title);b.setTextSize(15);
        b.setTextColor(primary?surface:accent);b.setBackground(background(primary?accent:(accent&0xffffff)|0x12000000));
        b.setPadding(dp(8),dp(8),dp(8),dp(8));b.setMinimumHeight(dp(48));b.setMinHeight(dp(48));
        b.setMinWidth(0);b.setMinimumWidth(0);b.setOnClickListener(click);return b;
    }
    void add(LinearLayout parent,View v){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);parent.addView(v,lp);
    }
    void state(String title,String value,boolean ready,Runnable click){
        LinearLayout row=new LinearLayout(host);row.setGravity(Gravity.CENTER_VERTICAL);
        boolean stack=narrow||value.length()>10;
        row.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        row.setMinimumHeight(dp(48));row.setPadding(0,dp(7),0,dp(7));
        row.setFocusable(true);row.setOnClickListener(v->click.run());row.setContentDescription(title+"，"+value);
        row.setBackground(background(0x00000000));
        TextView label=text(title,ink,16,false),status=text(value,ready?accent:muted,14,ready);
        row.addView(label,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1));
        status.setPadding(stack?0:dp(8),stack?dp(2):0,0,0);row.addView(status,-2,-2);
        body.addView(row,-1,-2);View line=new View(host);line.setBackgroundColor(divider);body.addView(line,-1,1);
    }
    AlertDialog dialog(String name){
        TextView heading=text(name,ink,21,true);heading.setBackgroundColor(surface);
        heading.setPadding(dp(18),dp(16),dp(18),dp(8));
        AlertDialog d=new AlertDialog.Builder(host).setCustomTitle(heading).setView(scroll).create();
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(surface));
        d.setOnShowListener(ignore->{
            int width=Math.min(dp(520),host.getResources().getDisplayMetrics().widthPixels-dp(24));
            if(width>0)d.getWindow().setLayout(width,-2);
            for(int i:new int[]{-1,-2,-3})if(d.getButton(i)!=null)d.getButton(i).setTextColor(accent);
        });
        return d;
    }
}
