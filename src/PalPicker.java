package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

final class PalPicker {
    static final String[] zh={"薄荷猫","蜜糖熊","熊猫","月兔","橘子狐","曲奇犬","云朵考拉","桃桃猪","奶糖虎","向阳狮","牧场小牛","榛果鹿","栗子小熊猫","豹豹糖","蓝冰企鹅","布丁鸡","青团蛙","雪团海豹","奶茶水獭","夜星鸮","松果刺猬","绒球羊","甜杏松鼠","泡泡六角螈","歪冠鹅","早八吐司","虾到呆","刺头花","躺平橘","委屈蛋","对眼蛙","红帽菇","鱼有点懵","酷太阳","蹦跶兔","招财喵","小雨团","滑板肠","摇摆星","软糖水母","呼噜包","飞碟豆","鼓手鸡","火箭企鹅","泡泡鱼", "困困鱼", "充气河豚", "蝴蝶结鱼", "翻滚鱼", "太空鱼", "大厨鱼", "拳击鱼", "小灯笼", "耳机鱼", "国王鱼", "竹蜻蜓", "发芽鱼", "摇摆绅士", "奶茶鱼", "墨镜鱼", "斗笠鱼", "泳圈鱼", "魔法鱼", "比心鱼"};
    static final String[] en={"Mint cat","Honey bear","Panda","Moon bunny","Fox","Puppy","Koala","Piglet","Tiger","Lion","Calf","Fawn","Red panda","Leopard","Penguin","Chick","Frog","Seal","Otter","Owl","Hedgehog","Sheep","Squirrel","Axolotl","King goose","Toast","Shrimp","Spike","Loaf cat","Sad egg","Googly frog","Mushroom","Puzzled fish","Cool bloom","Hop","Lucky cat","Rainy","Skater","Twinkle","Jelly","Snore","UFO bean","Drummer","Rocket","Bubbles", "Snoozer", "Puffer", "Ribbon", "Roll", "Cosmos", "Chef", "Boxer", "Lantern", "DJ", "King", "Copter", "Sprout", "Dandy", "Boba", "Shades", "Fisher", "Float", "Mage", "Love"};
    static void use(Dashboard a,int index){
        a.p.edit().putInt("pet",index<4?index:index+1).apply();
        a.show(DashLayout.PET,true);
    }
    static int index(Dashboard a){
        int id=a.p.getInt("pet",0);return id==4?-1:id>4?id-1:id;
    }
    static void next(Dashboard a){use(a,(index(a)+1)%(zh.length+1));}
    static void interactions(Dashboard a){
        LinearLayout box=new LinearLayout(a);box.setOrientation(1);
        String[] keys={"palBounce","palThrow","palRoam"};
        String[] names={t("轻点回弹","Tap to bounce"),t("甩动后弹回","Toss and spring back"),t("在附近漫游 · 显示歌词时暂停","Roam nearby · pauses for lyrics")};
        for(int i=0;i<keys.length;i++){
            String key=keys[i];
            CheckBox option=new CheckBox(a);option.setText(names[i]);
            option.setChecked(a.p.getBoolean(key,i!=2));
            option.setOnCheckedChangeListener((v,on)->{
                a.p.edit().putBoolean(key,on).apply();
                a.stage.motion.reset(android.os.SystemClock.uptimeMillis());a.stage.invalidate();
            });
            box.addView(option);
        }
        TextView hint=new TextView(a);
        hint.setText(t("自定义形象可分别设置待机、轻点和拖动。支持 PNG、静态 WebP、GIF。动作只用于自定义形象。","Custom avatar only · PNG, still WebP or GIF for idle, tap and drag."));
        hint.setPadding(a.dp(12),a.dp(10),a.dp(12),a.dp(12));box.addView(hint);
        String[] roles={t("待机形象","Idle"),t("轻点动作","Tap"),t("拖动动作","Drag")};
        for(int i=1;i<=3;i++){
            int slot=i;
            LinearLayout row=new LinearLayout(a);
            a.bar(row,a.button(roles[i-1]+(a.palFile(i).exists()?t(" · 替换"," · Replace"):t(" · 导入"," · Import")),v->a.pickPal(slot)));
            if(i>1&&a.palFile(i).exists())a.bar(row,a.button(t("移除","Remove"),v->{
                if(a.palFile(slot).delete()){
                    a.mediaGeneration[slot]++;a.stage.actions[slot]=null;row.removeView(v);
                    ((Button)row.getChildAt(0)).setText(roles[slot-1]+t(" · 导入"," · Import"));
                    a.stage.invalidate();
                }
            }));
            box.addView(row);
        }
        if(a.file(true).exists())box.addView(a.button(t("使用已保存的自定义形象","Use saved companion"),v->{a.put("pet",4);a.show(DashLayout.PET,true);}));
        ScrollView scroll=new ScrollView(a);scroll.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(t("桌宠互动","Pet interactions")).setView(scroll)
            .setPositiveButton(t("完成","Done"),null).show();
        a.petDialog=dialog;
    }
    static void open(Dashboard a){
        if(a.isFinishing()||a.isDestroyed())return;
        String[] names=java.util.Arrays.copyOf(Lang.en?en:zh,165);
        int pack=WhalePack.kind(a);
        names[64]=pack==0?t("静态形象","Still"):t("自动互动","Auto");
        System.arraycopy(Whale.names(a.getAssets()),0,names,65,100);
        android.util.LruCache<Integer,Bitmap> previews=new android.util.LruCache<>(18);
        GridView grid=new GridView(a);
        grid.setNumColumns(a.wide?5:3);grid.setBackgroundColor(0xff0c1829);
        int gap=a.dp(6);grid.setPadding(gap,gap,gap,gap);grid.setVerticalSpacing(gap);grid.setHorizontalSpacing(gap);
        LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);
        LinearLayout tabs=new LinearLayout(a);
        LinearLayout actions=new LinearLayout(a);
        a.bar(actions,a.button(t("桌宠互动","Pet interactions"),v->interactions(a)));
        Button manage=a.button(WhalePack.label(a),null);
        a.bar(actions,manage);
        panel.addView(actions,-1,a.dp(48));
        panel.addView(tabs,-1,a.dp(46));
        panel.addView(grid,-1,Math.min(a.dp(440),Math.max(a.dp(108),a.getResources().getDisplayMetrics().heightPixels-a.dp(264))));
        int[] start={64,44,24,34,0},count={pack+1,20,10,10,24};
        int selected=index(a);
        int[] group={selected>=64||selected<0?0:selected>=44?1:selected>=34?3:selected>=24?2:4};
        java.util.function.IntUnaryOperator at=n->group[0]==0&&pack==WhaleStore.LITE&&n>0?
            65+WhaleIndex.LITE[n-1]:start[group[0]]+n;
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return count[group[0]];}
            public Object getItem(int n){return names[at.applyAsInt(n)];}
            public long getItemId(int n){return at.applyAsInt(n);}
            public View getView(int pos,View old,ViewGroup parent){
                int i=at.applyAsInt(pos);
                LinearLayout item=new LinearLayout(a);item.setOrientation(1);
                boolean on=index(a)==i&&a.shown(DashLayout.PET);
                GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(a.dp(15));
                bg.setColor(on?0xff184657:0xff162a41);
                if(on)bg.setStroke(a.dp(2),0xff8cecd9);
                item.setBackground(bg);
                item.setLayoutParams(new AbsListView.LayoutParams(-1,a.dp(102)));
                if(i>=64){
                    int action=i==64?Whale.IDLE:i-65;
                    ImageView icon=new ImageView(a);
                    icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    icon.setPadding(0,a.dp(4),0,0);
                    Bitmap bitmap=previews.get(action);
                    if(bitmap==null){
                        bitmap=Whale.preview(a,action);
                        if(bitmap!=null)previews.put(action,bitmap);
                    }
                    icon.setImageBitmap(bitmap);
                    item.addView(icon,-1,a.dp(74));
                }else item.addView(new View(a){
                    final Stickers art=new Stickers();
                    final RectF rect=new RectF();
                    protected void onDraw(Canvas c){
                        int r=Math.min(getWidth(),getHeight())/2,x=getWidth()/2;
                        rect.set(x-r,0,x+r,2*r);
                        art.draw(getResources(),c,rect,i<4?i:i+1);
                        if(i>=34&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(66);
                    }
                },-1,a.dp(74));
                TextView text=new TextView(a);text.setText((on?"✓ ":"")+names[i]);text.setGravity(Gravity.CENTER);
                text.setTextColor(on?0xff96ffea:Color.WHITE);text.setSingleLine();
                text.setAutoSizeTextTypeUniformWithConfiguration(8,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
                item.addView(text,-1,a.dp(24));return item;
            }
        };
        grid.setAdapter(adapter);
        String[] groups={t("大肥鱼","Whale"),t("小鱼","Fish"),t("手绘","Art"),t("会动的","Animated"),t("经典","Classic")};
        Runnable mark=()->{
            for(int k=0;k<groups.length;k++){
                TextView tab=(TextView)tabs.getChildAt(k);
                tab.setTextColor(k==group[0]?0xff8cecd9:0xffc6d3e5);
                tab.setBackgroundColor(k==group[0]?0xff184657:0xff102137);
            }
        };
        for(int k=0;k<groups.length;k++){
            int n=k;
            TextView tab=new TextView(a);tab.setTextSize(12);tab.setGravity(Gravity.CENTER);tab.setText(groups[k]);
            tab.setOnClickListener(v->{group[0]=n;adapter.notifyDataSetChanged();grid.setSelection(0);mark.run();});
            tabs.addView(tab,new LinearLayout.LayoutParams(0,-1,1));
        }
        mark.run();
        AlertDialog d=new AlertDialog.Builder(a).setTitle(t("骑行伙伴 · 双击换一个","Companions · double tap to cycle"))
            .setView(panel).setNegativeButton(android.R.string.cancel,null)
            .setNeutralButton(t("隐藏","Hide"),(v,i)->a.show(DashLayout.PET,false))
            .setPositiveButton(t("更多设置","Options"),(v,i)->a.custom(DashLayout.PET)).create();
        grid.setOnItemClickListener((parent,v,i,id)->{use(a,at.applyAsInt(i));d.dismiss();});
        manage.setOnClickListener(v->{d.dismiss();WhalePack.manage(a);});
        d.show();
        for(int n=0;n<adapter.getCount();n++)if(at.applyAsInt(n)==selected){grid.setSelection(n);break;}
    }
}
