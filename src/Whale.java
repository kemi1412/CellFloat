package cn.cellfloat.monitor;

import android.content.res.AssetManager;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.*;
import java.util.*;
import java.util.zip.ZipFile;
import java.util.concurrent.*;

/** ID 65 is automatic. IDs 66..165 keep the order in whale/list.txt. */
final class Whale {
    static final int AUTO=65, IDLE=51;
    static final ExecutorService decoder=Executors.newSingleThreadExecutor();
    static String[] names(AssetManager assets){
        String[] result=new String[100];
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(assets.open("whale/list.txt"),"UTF-8"))){
            for(int i=0;i<100;i++)result[i]=reader.readLine();
        }catch(IOException e){Arrays.fill(result,"—");}
        return result;
    }
    final int pack;
    Whale(int pack){this.pack=pack;}
    static Bitmap preview(android.content.Context c,int id){
        if(id==IDLE)return thumb(c.getAssets(),id);
        try(ZipFile z=new ZipFile(WhalePack.file(c));InputStream in=WhaleStore.stream(z,id+".webp")){
            return BitmapFactory.decodeStream(in);
        }catch(IOException e){return null;}
    }
    static Bitmap thumb(AssetManager assets,int id){
        try(InputStream in=assets.open("whale/"+id+".webp")){return BitmapFactory.decodeStream(in);}
        catch(IOException e){return null;}
    }
    static final class Clip {
        final int id,width;
        final byte[][] frames;
        final int[] x,y;
        Clip(File file,int id)throws IOException{
            this.id=id;
            try(ZipFile zip=new ZipFile(file);DataInputStream in=new DataInputStream(new BufferedInputStream(WhaleStore.stream(zip,id+".bin"),65536))){
                int count=in.readUnsignedShort();width=in.readUnsignedShort();
                frames=new byte[count][];x=new int[count];y=new int[count];
                for(int i=0;i<count;i++){
                    x[i]=in.readUnsignedShort();y[i]=in.readUnsignedShort();
                    in.readFully(frames[i]=new byte[in.readInt()]);
                }
            }
        }
    }
    final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    final Random random=new Random();
    final RectF dst=new RectF();
    Clip clip;
    Bitmap frame;
    boolean busy,riding;
    long start,lastTap;
    int current=-1,displayed=-1,shown=-1,auto=IDLE,reply=71,lastChoice=-1;
    int action(int choice,long tap,boolean dragging,float speed,long now){
        if(choice!=lastChoice){auto=IDLE;lastChoice=choice;lastTap=tap;}
        if(dragging)return 91;
        if(tap>0&&now-tap<3400){
            if(lastTap!=tap){lastTap=tap;reply=70+random.nextInt(5);}
            return reply;
        }
        if(choice!=AUTO)return choice-AUTO-1;
        if(!riding&&speed>=4)riding=true;
        else if(!(speed>1))riding=false;
        if(riding)return speed>=25?18:20;
        if(current==auto&&clip!=null&&clip.id==auto&&(now-start)*12>=clip.frames.length*1000L){
            if(auto==IDLE){
                do{auto=pack==WhaleStore.LITE?WhaleIndex.LITE[random.nextInt(pack)]:random.nextInt(100);}while(auto==IDLE||auto==91||auto>=70&&auto<=74||auto>=5&&auto<=10);
            }else auto=IDLE;
        }
        return auto;
    }
    void draw(View v,Canvas c,RectF r,int choice,long tap,boolean dragging,float speed,boolean playing){
        if(pack==0){
            if(frame==null)frame=thumb(v.getResources().getAssets(),IDLE);
            if(frame!=null)c.drawBitmap(frame,null,r,paint);
            return;
        }
        long now=SystemClock.uptimeMillis();
        int id=action(choice,tap,dragging,speed,now);
        if(current!=id){current=id;start=now;shown=-1;}
        Clip cached=clip!=null&&clip.id==id?clip:null;
        int index=cached==null||!playing?0:(int)((now-start)*12/1000%cached.frames.length);
        if(!busy&&index!=shown){
            busy=true;
            File file=WhalePack.file(v.getContext());
            decoder.execute(()->{
                try{
                    Clip next=cached==null?new Clip(file,id):cached;
                    byte[] bytes=next.frames[index];
                    Bitmap image=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                    v.post(()->{
                        busy=false;
                        if(current==id){clip=next;frame=image;displayed=shown=index;}
                        v.invalidate();
                    });
                }catch(IOException|RuntimeException error){v.post(()->busy=false);}
            });
        }
        if(frame!=null&&clip!=null&&displayed>=0){
            float z=r.width()/clip.width;
            float left=r.centerX()+(clip.x[displayed]-192)*z,top=r.centerY()+(clip.y[displayed]-108)*z;
            dst.set(left,top,left+frame.getWidth()*z,top+frame.getHeight()*z);
            c.drawBitmap(frame,null,dst,paint);
        }
        if(playing&&!busy)v.postInvalidateDelayed(84-(now-start)*12%1000/12);
    }
}
