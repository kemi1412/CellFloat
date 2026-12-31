package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import static cn.cellfloat.monitor.Lang.t;

/** Keep edits local until Apply. The settings preview uses a fixed sample spectrum. */
final class MusicStyle {
    final MusicPanel player;
    final Dashboard host;
    final RidePanels panels;
    final SeekBar[] bars=new SeekBar[3];
    final TextView[] values=new TextView[3];
    final int[] rgb=new int[3];
    final RadioGroup modes;
    final View preview;
    int style,mode;

    MusicStyle(MusicPanel panel){
        player=panel;host=panel.host;panels=panel.panels;
        SharedPreferences prefs=player.prefs;
        int color=prefs.getInt("lyricRGB",panels.ink);
        rgb[0]=Color.red(color);rgb[1]=Color.green(color);rgb[2]=Color.blue(color);
        mode=prefs.getInt("lyricMode",0);style=prefs.getInt("waveStyle",0);
        ScrollView scroll=new ScrollView(host);
        LinearLayout body=new LinearLayout(host);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16),0,dp(16),dp(8));scroll.addView(body);
        preview=new View(host){
            final MusicWave wave=new MusicWave();
            final Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas c){
                int w=getWidth(),h=getHeight();
                label.setTextAlign(Paint.Align.CENTER);label.setTextSize(dp(18));
                int ink=mode==1?color():panels.ink;
                label.setColor(ink);
                label.setShader(mode==2?new LinearGradient(w*.22f,0,w*.78f,0,LyricView.RAINBOW,null,Shader.TileMode.CLAMP):null);
                label.setShadowLayer(dp(2),0,dp(1),mode==2||FloatSkin.light(ink)?Color.BLACK:Color.WHITE);
                c.drawText(t("让旋律点亮夜空","Light up the night"),w*.5f,style==4?h*.58f:h*.35f,label);
                if(style!=4){
                    for(int i=0;i<wave.data.length;i++){
                        wave.display[i]=.18f+.68f*(float)Math.abs(Math.cos(.53*i))*(1-i/27f);
                        wave.data[i]=wave.display[i]/(1+i*.036f);
                    }
                    wave.draw(c,w*.5f,h*.69f,w*.88f,h*.46f,panels.accent,style);
                }
            }
        };
        preview.setBackground(panels.surface(panels.base,12));body.addView(preview,-1,dp(88));
        LinearLayout row=new LinearLayout(host);row.setGravity(Gravity.CENTER_VERTICAL);
        TextView waveLabel=new TextView(host);waveLabel.setText(t("波纹样式","Wave style"));row.addView(waveLabel);
        Spinner styles=new Spinner(host);
        String[] items={t("对称柱","Mirror bars"),t("双曲线","Curves"),t("点阵","Dots"),t("单向频谱","Spectrum"),t("关闭波纹","Off")};
        ArrayAdapter<String> adapter=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        styles.setAdapter(adapter);styles.setSelection(style);
        styles.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int i,long id){style=i;preview.invalidate();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        row.addView(styles,new LinearLayout.LayoutParams(0,dp(46),1));body.addView(row);
        modes=new RadioGroup(host);modes.setOrientation(LinearLayout.HORIZONTAL);
        String[] names={t("主题色","Theme"),"RGB",t("彩虹","Rainbow")};
        for(int i=0;i<3;i++){
            RadioButton b=new RadioButton(host);b.setText(names[i]);b.setTextSize(13);b.setId(View.generateViewId());
            modes.addView(b,new RadioGroup.LayoutParams(0,dp(42),1));
        }
        modes.check(modes.getChildAt(mode).getId());
        modes.setOnCheckedChangeListener((g,id)->{mode=g.indexOfChild(g.findViewById(id));preview.invalidate();});
        body.addView(modes);
        View palette=new View(host){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            final float[] hsv=new float[3];
            final int[] hues={Color.RED,Color.YELLOW,Color.GREEN,Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED};
            protected void onSizeChanged(int w,int h,int oldW,int oldH){
                if(w<=0||h<=0)return;
                p.setShader(new ComposeShader(new LinearGradient(0,0,w,0,hues,null,Shader.TileMode.CLAMP),
                    new LinearGradient(0,0,0,h,0x00ffffff,Color.WHITE,Shader.TileMode.CLAMP),PorterDuff.Mode.SRC_OVER));
            }
            protected void onDraw(Canvas c){c.drawRoundRect(0,0,getWidth(),getHeight(),dp(7),dp(7),p);}
            public boolean onTouchEvent(MotionEvent e){
                if(e.getActionMasked()==MotionEvent.ACTION_CANCEL)return true;
                getParent().requestDisallowInterceptTouchEvent(true);
                hsv[0]=Math.max(0,Math.min(359.99f,360*e.getX()/getWidth()));
                hsv[1]=Math.max(0,Math.min(1,1-e.getY()/getHeight()));hsv[2]=1;
                int col=Color.HSVToColor(hsv);
                rgb[0]=Color.red(col);rgb[1]=Color.green(col);rgb[2]=Color.blue(col);
                for(int i=0;i<3;i++)bars[i].setProgress(rgb[i]);
                update();return true;
            }
        };
        // Android 8 cannot combine two LinearGradients on the hardware canvas.
        if(android.os.Build.VERSION.SDK_INT<28)palette.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        palette.setContentDescription(t("滑动选择歌词颜色","Slide to pick lyric color"));body.addView(palette,-1,dp(66));
        for(int i=0;i<3;i++){
            final int index=i;
            LinearLayout line=new LinearLayout(host);line.setGravity(Gravity.CENTER_VERTICAL);
            values[i]=new TextView(host);values[i].setTextSize(13);line.addView(values[i],dp(56),-2);
            SeekBar bar=bars[i]=new SeekBar(host);bar.setMax(255);bar.setProgress(rgb[i]);
            bar.setContentDescription(new String[]{"Red","Green","Blue"}[i]);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){}
                public void onProgressChanged(SeekBar b,int v,boolean user){if(user){rgb[index]=v;update();}}
                public void onStopTrackingTouch(SeekBar b){}
            });
            line.addView(bar,new LinearLayout.LayoutParams(0,dp(38),1));body.addView(line);
        }
        CheckBox filter=new CheckBox(host),auto=new CheckBox(host);
        filter.setText(t("扫描时过滤录音、铃声及短音频","Filter recordings, alerts and short audio"));
        auto.setText(t("自动匹配歌词 · 向 LRCLIB 发送歌名、歌手","Auto lyrics · send title and artist to LRCLIB"));
        filter.setChecked(prefs.getBoolean("musicFilter",true));
        auto.setChecked(prefs.getBoolean("autoLyrics",true));
        CheckBox cloud=new CheckBox(host);
        cloud.setText(t("网易云歌词备选 · LRCLIB 未匹配时发送歌名和歌手","NetEase fallback · send title and artist on a miss"));
        cloud.setChecked(prefs.getBoolean("cloudLyrics",true));
        body.addView(filter);body.addView(auto);body.addView(cloud);
        labels();
        new AlertDialog.Builder(host).setTitle(t("播放器设置","Player settings")).setView(scroll)
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("应用","Apply"),(dialog,n)->{
                prefs.edit().putBoolean("cloudLyrics",cloud.isChecked()).putBoolean("musicFilter",filter.isChecked()).putBoolean("autoLyrics",auto.isChecked()).putInt("waveStyle",style)
                    .putInt("lyricMode",mode).putInt("lyricRGB",color()).apply();
                panels.nowPlaying.layoutMusic();player.line.invalidate();player.update();
            }).show();
    }
    int dp(int x){return host.dp(x);}
    int color(){return Color.rgb(rgb[0],rgb[1],rgb[2]);}
    void labels(){for(int i=0;i<3;i++)values[i].setText(String.format(Locale.ROOT,"%c  %d","RGB".charAt(i),rgb[i]));}
    void update(){modes.check(modes.getChildAt(1).getId());labels();preview.invalidate();}
}
