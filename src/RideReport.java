package cn.cellfloat.monitor;

import android.app.*;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

final class RideReport {
    static final int BG=0xff081320,CARD=0xff112337,INK=0xffeff6ff,MUTED=0xff9eb4ca,MINT=0xff62ead2,
        BLUE=0xff76baff,AMBER=0xffffbb79,VIOLET=0xffc2acff;
    static String f(String format,Object... args){return String.format(Locale.US,format,args);}
    static String duration(long ms){long n=ms/1000;return f("%02d:%02d:%02d",n/3600,n/60%60,n%60);}
    static String date(long at){return android.text.format.DateFormat.format("yyyy/MM/dd  HH:mm",at).toString();}
    static String time(long at){return android.text.format.DateFormat.format("MM/dd  HH:mm:ss",at).toString();}
    final Activity a;
    final RideBook b;
    final SharedPreferences ui;
    final Dialog dialog;
    final LinearLayout body,header;
    final ScrollView scroll;
    String id;
    int span,sort;
    RideReport(Activity host,String title){
        a=host;b=RideBook.get(a);b.expire();ui=a.getSharedPreferences("ui",0);
        dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
        Window w=dialog.getWindow();w.setStatusBarColor(BG);w.setNavigationBarColor(BG);
        LinearLayout root=column();root.setBackgroundColor(BG);
        int side=Math.max(dp(16),(a.getResources().getDisplayMetrics().widthPixels-dp(680))/2);
        root.setPadding(side,dp(6),side,0);
        header=row(root);
        TextView back=text(header,"‹",34,MINT,true);back.setGravity(Gravity.CENTER);
        back.setContentDescription(t("返回","Back"));back.setOnClickListener(v->dialog.dismiss());
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(40),dp(48)));
        weight(text(header,title,21,INK,true));
        scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(false);
        body=column();body.setPadding(0,dp(4),0,dp(28));scroll.addView(body);root.addView(scroll,-1,0);
        ((LinearLayout.LayoutParams)scroll.getLayoutParams()).weight=1;
        dialog.setContentView(root);dialog.show();w.setLayout(-1,-1);
    }
    int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout box=new LinearLayout(a);box.setOrientation(1);return box;}
    LinearLayout row(LinearLayout parent){
        LinearLayout r=new LinearLayout(a);r.setGravity(Gravity.CENTER_VERTICAL);parent.addView(r,-1,-2);return r;
    }
    void gap(LinearLayout parent,int n){parent.addView(new View(a),-1,dp(n));}
    void weight(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    TextView text(LinearLayout box,String s,int size,int color,boolean bold){
        TextView v=new TextView(a);v.setTextSize(size);v.setTextColor(color);v.setText(s);
        if(bold)v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        v.setGravity(Gravity.CENTER_VERTICAL);box.addView(v,-2,-2);return v;
    }
    GradientDrawable bg(int first,int second,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{first,second});
        d.setCornerRadius(dp(radius));d.setStroke(dp(1),0x197ebddd);return d;
    }
    LinearLayout card(boolean hero){
        gap(body,12);LinearLayout c=column();c.setPadding(dp(16),dp(15),dp(16),dp(15));
        c.setBackground(hero?bg(0xff13424a,0xff14294a,21):bg(CARD,0xff0e1d2e,18));
        body.addView(c,-1,-2);return c;
    }
    TextView action(LinearLayout parent,String label,Runnable job){
        TextView v=text(parent,label,14,MINT,true);v.setMinHeight(dp(44));v.setGravity(Gravity.CENTER);
        v.setOnClickListener(x->job.run());return v;
    }
    interface Choice{void select(int i);}
    void tabs(LinearLayout parent,String[] names,int selected,Choice job){
        gap(parent,10);LinearLayout r=row(parent);r.setBackground(bg(0xff0c1b2b,0xff0c1b2b,14));
        r.setPadding(dp(3),dp(3),dp(3),dp(3));
        for(int i=0;i<names.length;i++){
            final int k=i;TextView v=action(r,names[i],()->job.select(k));weight(v);
            v.setTextSize(13);v.setTextColor(i==selected?MINT:MUTED);
            if(i==selected)v.setBackground(bg(0xff17474b,0xff193650,11));
        }
    }
    void note(String s){gap(body,12);text(body,s,13,MUTED,false).setLineSpacing(dp(3),1);}
    void reset(){body.removeAllViews();scroll.scrollTo(0,0);}
    void devices(String prefix,SharedPreferences prefs,Runnable render){
        TreeSet<String> ids=new TreeSet<>();
        for(String k:prefs.getAll().keySet())if(k.startsWith(prefix+"ride.")||k.equals(prefix+"gps"))ids.add(k.substring(prefix.length()));
        if(ids.isEmpty())return;
        if(id==null||!ids.contains(id))id=ids.contains(b.id)?b.id:ids.first();
        HorizontalScrollView tray=new HorizontalScrollView(a);tray.setHorizontalScrollBarEnabled(false);
        LinearLayout r=new LinearLayout(a);tray.addView(r);body.addView(tray,-1,-2);
        for(String key:ids){
            String title=b.name(key);
            if(title.equals("BMS"))title+=" · "+key.substring(Math.max(0,key.length()-5));
            TextView v=action(r,title,()->{id=key;if(prefix.equals("samples."))span=-1;render.run();});
            v.setPadding(dp(12),0,dp(12),0);
            if(key.equals(id)){
                v.setBackground(bg(0xff17454c,0xff16334b,14));tray.post(()->tray.scrollTo(v.getLeft(),0));
            }else v.setTextColor(MUTED);
        }
    }
    static void charts(Activity a,String id){
        RideReport page=new RideReport(a,t("历史曲线","History"));page.id=id;page.span=-1;
        page.action(page.header,t("刷新","Refresh"),page::traces);page.traces();
    }
    void traces(){
        reset();devices("samples.",ui,this::traces);
        TraceData d=TraceData.read(ui.getString("samples."+id,""),0,Long.MAX_VALUE);
        if(d.count==0){note(t("连接保护板后约每 5 秒记录一次。","Connect a BMS to sample every 5 seconds."));return;}
        if(span<0)span=d.at[d.count-1]-d.at[0]>1800000?2:0;
        tabs(body,new String[]{t("全部","All"),t("近 5 分钟","5 min"),t("近 15 分钟","15 min")},span,i->{span=i;traces();});
        if(span!=0){
            long end=d.at[d.count-1];d=TraceData.read(ui.getString("samples."+id,""),end-(span==1?5:15)*60000L,end);
        }
        plots(d);
    }
    void plots(TraceData d){
        note(time(d.at[0])+"  →  "+time(d.at[d.count-1])+"   ·   "+d.count+t(" 点"," samples"));
        LinearLayout bar=row(body);
        TextView cursor=text(bar,"",14,MINT,true);weight(cursor);
        RidePlot[] plots=new RidePlot[6];
        RidePlot.Pick select=i->{
            cursor.setText(i<0?t("横滑曲线同步查数","Slide to inspect"):time(d.at[i]));
            for(RidePlot p:plots)if(p!=null){p.index=i;p.invalidate();}
        };
        action(bar,t("最新","Latest"),()->select.select(-1));
        String[] names={t("总电压","Voltage"),t("电流","Current"),t("电池探头均温","Probe mean"),t("功率 · 原始方向","Power · raw"),t("GPS 速度","GPS speed"),t("最大压差","Cell spread")};
        String[] units={"V","A","°C","W","km/h","mV"};int[] colors={MINT,BLUE,AMBER,VIOLET,0xff98e280,0xffff91a9};
        for(int i:new int[]{4,5,0,1,3,2}){
            if(i==2&&!d.available(i))continue;
            RidePlot p=plots[i]=new RidePlot(a,d,i,names[i],units[i],colors[i]);
            p.pick=select;card(false).addView(p,-1,dp(182));
        }
        select.select(-1);
        note(t("最近 360 条采样，时间范围以最后一次采样为准。超过 12 秒的间隔留空。功率由电压和电流计算。","Last 360 samples. Gaps over 12 s are blank. Raw power = V × A."));
    }
    TextView stat(LinearLayout r,String title,int color){
        LinearLayout c=column();r.addView(c);weight(c);
        text(c,title,12,MUTED,false);gap(c,3);
        TextView v=text(c,"",18,color,true);v.setSingleLine();v.setAutoSizeTextTypeUniformWithConfiguration(10,18,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(28)));return v;
    }
    final class Metrics {
        final LinearLayout hero=card(true);
        final TextView tag=text(hero,"",13,MINT,true),distance=text(hero,"",36,INK,true);
        final TextView elapsed,avg,peak,energy,back,rate,outPeak,inPeak,soc,coverage;
        final LinearLayout battery;
        final ProgressBar meter;
        final TextView reason,thermal;
        Metrics(){
            gap(hero,10);LinearLayout r=row(hero);
            elapsed=stat(r,t("移动时间","Moving"),INK);avg=stat(r,t("均速 km/h","Avg km/h"),MINT);peak=stat(r,t("最高 km/h","Max km/h"),INK);
            battery=card(false);text(battery,t("能量收支","Energy balance"),16,INK,true);
            gap(battery,12);r=row(battery);
            energy=stat(r,"",AMBER);back=stat(r,"",MINT);rate=stat(r,t("净耗 Wh/km","Net Wh/km"),INK);
            gap(battery,10);r=row(battery);outPeak=stat(r,"",AMBER);inPeak=stat(r,"",MINT);soc=stat(r,t("电量 %","SOC %"),INK);
            gap(battery,12);coverage=text(battery,"",13,MUTED,false);
            meter=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);meter.setMax(100);
            meter.setProgressTintList(android.content.res.ColorStateList.valueOf(MINT));battery.addView(meter,-1,dp(12));
            thermal=text(battery,"",14,AMBER,true);
            reason=text(battery,"",12,MUTED,false);
        }
        void label(TextView v,String s){((TextView)((LinearLayout)v.getParent()).getChildAt(0)).setText(s);}
        void bind(RideMeter r,int sign,String title){
            thermal.setVisibility(Double.isFinite(r.hot)?View.VISIBLE:View.GONE);
            thermal.setText(t("本段最高温度  ","Peak temp  ")+f("%.1f °C",r.hot)+(r.probe>0?t("   ·   探头 #","   ·   Probe #")+r.probe:""));
            tag.setText((r.manual?"GO   ·   ":"")+title);distance.setText(f("%.2f km",r.km));elapsed.setText(duration(r.ms));
            avg.setText(r.ms>0?f("%.1f",r.avg()):"—");peak.setText(r.maxSpeed>0?f("%.1f",r.maxSpeed):"—");
            boolean raw=sign==0,neg=sign<0,ok=r.covered>0;
            String out=raw?t("正向","Pos"):t("输出","Out"),in=raw?t("负向","Neg"):t("回充","In");
            label(energy,out+" Wh");label(back,in+" Wh");label(outPeak,out+t("峰值 W"," peak W"));label(inPeak,in+t("峰值 W"," peak W"));
            energy.setText(ok?f("%.1f",neg?r.negativeWh:r.positiveWh):"—");back.setText(ok?f("%.1f",neg?r.positiveWh:r.negativeWh):"—");
            outPeak.setText(ok?f("%.0f",neg?r.negativePeak:r.positivePeak):"—");inPeak.setText(ok?f("%.0f",neg?r.positivePeak:r.negativePeak):"—");
            rate.setText(Double.isFinite(r.rate(sign))?f("%.1f",r.rate(sign)):"—");
            soc.setText(r.first<0?"—":r.first+" → "+r.last);
            int pct=r.ms>0?(int)Math.round(100.0*r.covered/r.ms):0;
            coverage.setText(t("时间覆盖  ","Time  ")+pct+f("%%    ·    %.2f km ",r.matchedKm)+t("已配对","paired"));meter.setProgress(pct);
            reason.setText(!ok?t("暂无同步电池数据","No paired battery data"):raw?t("确认放电方向后可计算净能耗。","Set discharge polarity to calculate net energy."):
                !Double.isFinite(r.rate(sign))?t("需配对 200 米，且时间、里程覆盖均达 80%。","Needs 200 m paired and 80% coverage of time and distance."):
                t("仅统计移动时段，回充可能包含充电。","Moving intervals only. Input may include charging."));
        }
    }
    static void show(Activity a){new RideReport(a,t("骑行与能耗","Ride energy")).live();}
    void live(){
        action(header,t("行程记录","Trips"),()->history(a));
        Metrics metrics=new Metrics();
        LinearLayout graph=card(false);
        Power power=new Power(a);graph.addView(power,-1,dp(150));
        TextView hint=text(graph,"",12,MUTED,false);
        LinearLayout controls=column();body.addView(controls,-1,-2);
        String[] signs={t("原始正负","Raw"),t("放电为正","Out +"),t("放电为负","Out −")};
        gap(body,14);TextView end=action(body,t("结束并保存行程","Save and finish"),()->{
            b.expire();
            if(!b.canSave()){Toast.makeText(a,t("至少骑行 10 秒和 20 米","Requires 10 s and 20 m"),0).show();return;}
            b.finish();history(a);
        });
        end.setBackground(bg(0xff18504f,0xff193b64,14));end.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(50)));
        note(t("仅记录移动区间。停止移动 2 分钟后自动结算。放电方向按设备保存，也用于已保存的行程。","Moving time only. Auto finish after 2 minutes idle. Polarity applies to this device’s history."));
        Runnable tick=new Runnable(){
            int last=9;
            public void run(){
                b.expire();int sign=b.sign();
                if(!b.id.equals(id)||sign!=last){
                    id=b.id;last=sign;controls.removeAllViews();
                    if(!id.equals("gps"))tabs(controls,signs,sign==0?0:sign>0?1:2,i->{
                        if(id.equals(b.id))b.prefs.edit().putInt("sign."+id,new int[]{0,1,-1}[i]).apply();
                    });
                }
                metrics.bind(b.ride,sign,b.name(id)+"   ·   "+(b.ride.ms>0?time(b.ride.start):t("等待移动 · 请开启精准定位","Waiting for GPS movement")));
                boolean gps=id.equals("gps");
                graph.setVisibility(gps?View.GONE:View.VISIBLE);
                metrics.battery.setVisibility(gps?View.GONE:View.VISIBLE);
                hint.setText(sign==0?t("橙色为正功率，青色为负功率","Orange +   /   Mint −"):t("橙色为输出，青色为回充","Orange output   /   Mint input"));
                power.invalidate();body.postDelayed(this,750);
            }
        };
        dialog.setOnDismissListener(d->body.removeCallbacks(tick));tick.run();
    }
    static void history(Activity a){new RideReport(a,t("行程记录","Trips")).records();}
    void records(){
        reset();devices("trips.",b.prefs,this::records);
        if(id==null){note(t("暂无已结束行程。骑行至少 10 秒和 20 米后可保存。","No saved trips. Ride for at least 10 s and 20 m."));return;}
        String log=b.prefs.getString("trips."+id,"");
        tabs(body,new String[]{t("最近 100 次","Last 100"),t("近 7 天","7 days"),t("近 30 天","30 days")},span,i->{span=i;records();});
        long since=span==0?0:System.currentTimeMillis()-(span==1?7:30)*86400000L;
        ArrayList<RideMeter> list=TraceData.trips(log,since,sort);
        RideSummary totals=new RideSummary(list);
        LinearLayout hero=card(true);
        text(hero,t("所选行程  ·  ","Selected  ·  ")+list.size()+t(" 次"," rides"),13,MINT,true);
        text(hero,f("%.2f km",totals.km),32,INK,true);
        LinearLayout r=row(hero);
        stat(r,t("移动时间","Moving"),INK).setText(duration(totals.ms));
        stat(r,t("均速 km/h","Avg km/h"),MINT).setText(totals.ms==0?"—":f("%.1f",totals.speed));
        stat(r,t("最远 km","Longest km"),INK).setText(f("%.2f",totals.longest));
        if(totals.ms>0)text(hero,t("功率采样覆盖率 ","Power coverage ")+f("%.1f%%",totals.coverage)+"   ·   GO "+totals.manual+" / "+list.size(),13,MINT,false);
        gap(hero,9);text(hero,t("本机累计   ","All time   ")+b.prefs.getLong("count."+id,0)+t(" 次"," trips")+f("  ·  %.2f km",b.prefs.getLong("metres."+id,0)/1000.),12,MUTED,false);
        if(list.isEmpty()){note(t("此范围内没有已保存的行程。","No rides in this range."));return;}
        tabs(body,new String[]{t("最新优先","Newest"),t("里程最长","Longest"),t("均速最快","Fastest")},sort,i->{sort=i;records();});
        int sign=b.prefs.getInt("sign."+id,0);
        for(int i=0;i<list.size();i++){
            RideMeter trip=list.get(i);int pos=i;
            LinearLayout c=card(false);r=row(c);
            weight(text(r,(trip.manual?"GO   ·   ":"")+date(trip.start),14,MUTED,false));text(r,"›",20,MINT,true);
            r=row(c);weight(text(r,f("%.2f km",trip.km),22,INK,true));
            text(r,f("%.1f km/h",trip.avg()),16,MINT,true);
            gap(c,6);
            LinearLayout track=row(c);track.setBackgroundColor(0xff233b52);
            View bar=new View(a);bar.setBackground(bg(MINT,BLUE,3));track.setWeightSum(1);
            track.addView(bar,new LinearLayout.LayoutParams(0,dp(4),totals.longest>0?(float)(trip.km/totals.longest):0f));
            gap(c,9);
            String sub=Double.isFinite(trip.rate(sign))?f("%.1f Wh/km",trip.rate(sign)):trip.first>=0?trip.first+"% → "+trip.last+"%":t("无电量记录","No SOC");
            text(c,duration(trip.ms)+"     ·     "+sub,13,MUTED,false);
            c.setOnClickListener(v->{
                RideReport page=new RideReport(a,t("行程详情","Trip details"));
                page.detail(id,list,pos);
                page.dialog.setOnDismissListener(d->{
                    if(dialog.isShowing()&&sign!=b.prefs.getInt("sign."+id,0)){
                        int y=scroll.getScrollY();records();scroll.post(()->scroll.scrollTo(0,y));
                    }
                });
            });
        }
    }
    void detail(String key,List<RideMeter> trips,int pos){
        reset();RideMeter trip=trips.get(pos);
        text(body,b.name(key),14,MINT,true);
        note(date(trip.start)+"  →  "+date(trip.end));
        Metrics m=new Metrics();m.bind(trip,b.prefs.getInt("sign."+key,0),t("骑行里程","Ride distance"));
        if(!key.equals("gps")&&trip.covered>0){
            int sign=b.prefs.getInt("sign."+key,0);
            note(t("放电方向 · 按设备保存，请先核对保护板符号","Discharge polarity · Saved per device"));
            tabs(body,new String[]{t("原始正负","Raw"),t("放电为正","Out +"),t("放电为负","Out −")},sign==0?0:sign>0?1:2,i->{
                b.prefs.edit().putInt("sign."+key,new int[]{0,1,-1}[i]).apply();
                detail(key,trips,pos);
            });
        }
        LinearLayout nav=row(body);
        if(pos>0)weight(action(nav,t("‹ 上一条","‹ Previous"),()->detail(key,trips,pos-1)));
        if(pos+1<trips.size())weight(action(nav,t("下一条 ›","Next ›"),()->detail(key,trips,pos+1)));
        if(trips.size()>1){
            int other=pos==0?1:pos-1;
            LinearLayout c=card(false);TextView title=text(c,"",13,MUTED,false);
            LinearLayout r=row(c);
            TextView dist=stat(r,t("里程差 km","Δ km"),INK),speed=stat(r,t("均速差 km/h","Δ km/h"),MINT);
            TextView max=stat(r,t("峰速差 km/h","Δ max km/h"),BLUE);
            Choice compare=i->{
                RideMeter ref=trips.get(i);
                title.setText(t("本次对比  ","Compared with  ")+date(ref.start));
                dist.setText(f("%+.2f",trip.km-ref.km));speed.setText(f("%+.1f",trip.avg()-ref.avg()));
                max.setText(trip.maxSpeed>0&&ref.maxSpeed>0?f("%+.1f",trip.maxSpeed-ref.maxSpeed):"—");
            };
            compare.select(other);
            action(c,t("更换对比行程 ›","Change reference ›"),()->{
                RideReport picker=new RideReport(a,t("选择对比行程","Compare with"));
                for(int i=0;i<trips.size();i++)if(i!=pos){
                    int n=i;RideMeter ref=trips.get(i);
                    picker.action(picker.body,date(ref.start)+f("    %.2f km",ref.km),()->{compare.select(n);picker.dialog.dismiss();});
                }
            });
        }
        TraceData data=TraceData.read(ui.getString("samples."+key,""),trip.start,trip.end);
        if(data.count>0){note(t("行程内仍保留的采样片段","Retained samples during this ride"));plots(data);}
        else note(t("该行程仅有汇总，暂无对应的历史曲线。","Summary only. No retained samples for this ride."));
    }
    static final class Power extends RidePlot {
        final RideBook book;
        Power(Activity a){
            super(a,new TraceData(240,4),3,t("实时功率","Live power"),"W",MINT);book=RideBook.get(a);live=true;
        }
        protected void onDraw(Canvas c){
            to=SystemClock.elapsedRealtime();from=to-60000;data.count=0;
            int sign=book.sign()<0?-1:1;
            for(int j=0;j<book.times.length;j++){
                int i=(book.cursor+j)%book.times.length;long at=book.times[i];
                if(at<=0||at<from||at>to)continue;
                data.at[data.count]=at;data.v[3][data.count++]=book.power[i]*sign;
            }
            accent=data.count>0&&data.v[3][data.count-1]>0?AMBER:MINT;
            super.onDraw(c);
        }
    }
}
