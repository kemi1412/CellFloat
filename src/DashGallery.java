package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** The classic and Compose pages use the same picker and theme persistence. */
final class DashGallery {
    final Main a;
    final SharedPreferences prefs;
    final LinearLayout[] grids=new LinearLayout[2];
    final Button[] tabs=new Button[2];
    final Tile[] faces=new Tile[8+SkyFace.art.length];
    final Tile hero;
    final TextView active,caption;
    final String[] styles=Dashboard.themeNames(),scenery=SkyFace.names();
    int category=-1,last=-1;
    String name(int i){return i<8?styles[i]:scenery[i-8];}
    DashGallery(Main host,LinearLayout root){
        a=host;prefs=Weather.prefs(host);
        FrameLayout banner=new FrameLayout(a);
        hero=new Tile(a,true);banner.addView(hero,-1,-1);
        LinearLayout actions=new LinearLayout(a){
            @Override protected void onMeasure(int w,int h){
                int right=Math.round(MeasureSpec.getSize(w)*.43f);
                if(getPaddingRight()!=right)setPadding(a.dp(18),a.dp(16),right,a.dp(16));
                super.onMeasure(w,h);
            }
        };
        actions.setOrientation(LinearLayout.VERTICAL);
        caption=a.txt(t("当前主题","Current theme"),13,0xffc2dff4,true);a.add(actions,caption,0);
        active=a.txt("",22,Color.WHITE,true);a.add(actions,active,4);
        Button go=a.btn(t("全屏仪表   →","Full screen"),true,v->a.dashboard());
        go.setTextSize(15);go.setMinimumHeight(a.dp(48));go.setMinHeight(a.dp(48));
        go.setPadding(a.dp(14),a.dp(6),a.dp(14),a.dp(6));go.setBackground(a.glass(0xdd225963,0xde163353,25));
        LinearLayout.LayoutParams button=new LinearLayout.LayoutParams(-2,-2);button.topMargin=a.dp(18);actions.addView(go,button);
        banner.addView(actions,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL));
        banner.setMinimumHeight(a.dp(152));
        a.add(root,banner,12);
    }
    void mount(LinearLayout root){
        LinearLayout header=a.box(true);a.add(root,header,20);
        a.split(header,a.txt(t("仪表主题","Themes"),19,Main.INK,true),0);
        header.addView(a.txt(t("横竖屏共用","Both orientations"),13,Main.MUTED,false));
        LinearLayout selector=a.box(true);a.add(root,selector,10);
        selector.setBackground(a.rect(a.dark?0xff122236:0xffdfeaf4,17));int pad=a.dp(3);selector.setPadding(pad,pad,pad,pad);
        for(int i=0;i<2;i++){
            int target=i;Button tab=tabs[i]=a.btn(i==0?t("仪表盘  8","Dials  8"):t("风景  7","Scenery  7"),false,v->browse(target));
            tab.setMinHeight(a.dp(48));tab.setMinimumHeight(a.dp(48));a.split(selector,tab,i==0?0:pad);
            grids[i]=a.box(false);a.add(root,grids[i],0);
        }
        android.content.res.Configuration cfg=a.getResources().getConfiguration();
        int cols=cfg.screenWidthDp>=750&&cfg.fontScale<=1.15f?4:2;
        int labelHeight=a.dp(cfg.fontScale>1.2f?Math.round(36*cfg.fontScale):36);
        for(int family=0;family<2;family++){
            int count=family==0?8:scenery.length;
            for(int i=0;i<count;i+=cols){
                LinearLayout row=a.box(true);row.setGravity(Gravity.TOP);a.add(grids[family],row,10);
                for(int j=0;j<cols;j++){
                    if(i+j>=count){a.split(row,new Space(a),10);continue;}
                    int id=family*8+i+j;
                    LinearLayout item=a.box(false);item.setFocusable(true);item.setContentDescription(name(id));
                    item.setBackground(a.rect(a.dark?0xff142337:0xffffffff,16));item.setPadding(a.dp(3),a.dp(3),a.dp(3),a.dp(4));
                    Tile face=faces[id]=new Tile(a,false);face.bind(id);item.addView(face,-1,a.dp(86));
                    TextView label=a.txt(name(id),14,Main.INK,true);label.setGravity(Gravity.CENTER);label.setMinHeight(labelHeight);
                    label.setPadding(a.dp(3),a.dp(3),a.dp(3),a.dp(3));item.addView(label,-1,-2);
                    if(id<8)a.themes[id]=item;else a.scenes[id-8]=item;
                    item.setOnClickListener(v->select(id));Motion.press(item);a.split(row,item,j==0?0:10);
                }
            }
        }
    }
    void browse(int which){
        if(category==which)return;
        category=which;
        for(int i=0;i<2;i++){
            boolean on=which==i;grids[i].setVisibility(on?View.VISIBLE:View.GONE);tabs[i].setSelected(on);
            tabs[i].setTextColor(on?Color.WHITE:Main.MUTED);
            tabs[i].setBackground(on?a.glass(0xff056f80,0xff1653a4,14):a.rect(Color.TRANSPARENT,14));
        }
    }
    void select(int id){
        // Match the editor: explicit built-in selection leaves a cockpit override.
        prefs.edit().putInt("cockpit",0).apply();
        if(id<8)Dashboard.saveTheme(prefs,id);else SkyFace.select(prefs,id-8);
        a.refreshThemes();Motion.swap(hero);
    }
    void refresh(){
        int theme=Dashboard.sharedTheme(prefs),id=theme==SkyLayout.ID?8+SkyFace.scene(prefs):theme;
        int cockpit=Cabin.mode(prefs);
        boolean cabin=cockpit>0&&cockpit<CabinArt.scenes.length;
        boolean custom=prefs.getInt("photoTheme",-1)==theme||theme==SkyLayout.ID&&prefs.getBoolean("skyCustom",false);
        int selected=cabin||custom?-1:id;
        if(category<0||selected!=last)browse(id<8?0:1);
        last=selected;
        active.setText(custom?t("自定义图片","Custom photo"):cabin?Cabin.names()[cockpit]:name(id));
        caption.setText(custom?t("当前主题","Current theme"):cabin?t("当前座舱","Current cockpit"):t("主题预览","Theme preview"));
        hero.bind(custom?-1:cabin?8+CabinArt.scenes[cockpit]:id);
        for(int i=0;i<faces.length;i++){
            LinearLayout row=i<8?a.themes[i]:a.scenes[i-8];boolean on=i==selected;
            if(row.isSelected()==on)continue;
            row.setSelected(on);faces[i].setSelected(on);faces[i].invalidate();
            int base=a.dark?0xff142337:0xffffffff,ink=a.dark?Main.MINT:Main.TEAL;
            android.graphics.drawable.GradientDrawable bg=a.rect(on?(a.dark?0xff163b49:0xffd4f4ef):base,16);
            bg.setStroke(a.dp(1),on?ink:Color.TRANSPARENT);row.setBackground(bg);
            ((TextView)row.getChildAt(1)).setTextColor(on?ink:Main.INK);
        }
    }
    /** Miniature dials use the same scale and tick drawing as the riding dashboard. */
    static final class Tile extends View {
        final boolean large;
        int id=-2;Bitmap art;final RectF rect=new RectF();final Path clip=new Path();
        final Paint p=new Paint(3);final Dial dial=new Dial();
        Shader fill,shade;
        Tile(Main a,boolean hero){super(a);large=hero;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void bind(int next){
            if(next==id)return;id=next;art=null;fill=shade=null;
            if(id>=8&&isShown())loadScene();invalidate();
        }
        void loadScene(){
            if(id<8||art!=null)return;
            BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=large?2:4;
            art=BitmapFactory.decodeResource(getResources(),SkyFace.art[id-8],o);
        }
        @Override public void onVisibilityAggregated(boolean visible){super.onVisibilityAggregated(visible);if(visible)loadScene();}
        protected void onSizeChanged(int w,int h,int oldW,int oldH){fill=shade=null;}
        protected void onDraw(Canvas c){
            int w=getWidth(),h=getHeight();if(w<1||h<1)return;
            float u=getResources().getDisplayMetrics().density;
            int n=id<0?7:id;boolean landscape=n>=8;
            if(fill==null){
                float rad=u*(large?22:13);clip.rewind();clip.addRoundRect(0,0,w,h,rad,rad,Path.Direction.CW);
                int hi=landscape?SkyFace.shades[n-8]:Cluster.glow[n],lo=landscape?0xff071526:Cluster.base[n];
                fill=new LinearGradient(0,0,w,h,hi,lo,Shader.TileMode.CLAMP);
                shade=new LinearGradient(0,0,w,0,new int[]{0xf4081628,0xca081628,0x00081628},new float[]{0,.40f,.78f},Shader.TileMode.CLAMP);
            }
            c.save();c.clipPath(clip);p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setShader(fill);c.drawRect(0,0,w,h,p);p.setShader(null);
            if(landscape){
                if(art!=null){float scale=Math.max(w/(float)art.getWidth(),h/(float)art.getHeight());float dx=(w-art.getWidth()*scale)/2,dy=(h-art.getHeight()*scale)/2;
                    rect.set(dx,dy,w-dx,h-dy);c.drawBitmap(art,null,rect,p);}
            }else if(id>=0){
                float size=Math.min(h*.92f,w*(large?.38f:.76f));
                c.save();c.translate(w*(large?.77f:.50f)-size/2,(h-size)/2);
                dial.canvas=c;dial.draw(n,0,8,large?t("示例","DEMO"):"GPS","36.8","km/h",size,size,Cluster.accent[n]);dial.canvas=null;c.restore();
            }else Ink.icon(c,p,3,w*.77f,h*.50f,Math.min(w*.24f,h*.60f),0xff82eddb);
            if(large){p.setColor(Color.WHITE);p.setShader(shade);c.drawRect(0,0,w,h,p);p.setShader(null);}
            if(!large&&isSelected()){
                float x=w-u*15,y=u*15;p.setColor(0xff85f4d2);c.drawCircle(x,y,u*10,p);
                p.setColor(0xff07303b);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(u*2);
                c.drawLine(x-4*u,y,x-u,y+3*u,p);c.drawLine(x-u,y+3*u,x+4*u,y-3*u,p);
            }
            c.restore();
        }
    }
    private static final class Dial extends Cluster.Face {
        Canvas canvas;final Paint p=new Paint(3);
        void type(String text,float x,float y,float size,float max,int color,int weight){
            p.setTextAlign(Paint.Align.CENTER);FloatSkin.type(canvas,p,text,x,y,max,size,color,weight==2?FloatSkin.racing:weight==1?FloatSkin.bold:FloatSkin.medium);
        }
        void stroke(float x,float y,float u,float v,float width,int color){p.setColor(color);p.setStrokeWidth(Math.max(1,width));canvas.drawLine(x,y,u,v,p);}
        void arc(float x,float y,float r,float start,float sweep,float width,int color){p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(Math.max(1,width));canvas.drawArc(x-r,y-r,x+r,y+r,start,sweep,false,p);}
        void block(float x,float y,float w,float h,float corner,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);canvas.drawRoundRect(x,y,x+w,y+h,corner,corner,p);}
    }
}
