package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.time.*;
import org.json.JSONObject;

/** Fresh preview2 AVD only. No physical device, real position or user-selected media. */
public final class MediaCheck extends Instrumentation {
    private int checks;
    private Dashboard screen;
    private void verify(boolean ok,String what){
        if(!ok)throw new AssertionError(what);
        checks++;
    }
    private void main(Runnable action){
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw new AssertionError(error.get());
    }
    private void await(String what,BooleanSupplier ready){
        long until=SystemClock.elapsedRealtime()+60000;
        boolean[] result={false};
        do{
            main(()->result[0]=ready.getAsBoolean());
            if(result[0])break;
            SystemClock.sleep(200);
        }while(SystemClock.elapsedRealtime()<until);
        verify(result[0],what);
    }

    // Two 100 ms frames, red/transparent then transparent/green. Restore background.
    private void fixture(File f)throws IOException{
        String hex="47494638396102000100810000000000ff000000ff000000ff21ff0b4e45545343415045322e300301000000"
            +"21f904090a0000002c00000000020001000002020c0a00"
            +"21f904090a0000002c0000000002000100000202840a003b";
        try(OutputStream s=new FileOutputStream(f)){
            for(int i=0;i<hex.length();i+=2)s.write(Integer.parseInt(hex.substring(i,i+2),16));
        }
    }
    private void frames(Dashboard.Image image){
        verify(image.animated()&&image.movie.duration()==200,"animated GIF");
        Bitmap b=image.frameAt(10);
        verify(b.getPixel(0,0)==Color.RED&&Color.alpha(b.getPixel(1,0))==0,"first frame");
        b=image.frameAt(150);
        verify(Color.alpha(b.getPixel(0,0))==0&&b.getPixel(1,0)==Color.GREEN,
            "second frame "+Integer.toHexString(b.getPixel(0,0))+" "+Integer.toHexString(b.getPixel(1,0)));
        b=image.frameAt(215);
        verify(b.getPixel(0,0)==Color.RED&&Color.alpha(b.getPixel(1,0))==0,"loop");
    }
    private WeatherReading atCurrentTime(Object code,Object humidity,Object temperature){
        return new WeatherReading(code,humidity,temperature,LocalDateTime.now(ZoneOffset.UTC).toString(),System.currentTimeMillis());
    }
    private void weather(SharedPreferences p)throws Exception{
        JSONObject stored=new JSONObject("{\"current\":{\"time\":\"2026-12-18T07:45\",\"interval\":900,\"temperature_2m\":4.5,\"relative_humidity_2m\":86,\"weather_code\":3}}");
        WeatherReading r=Weather.parse(stored,Instant.parse("2026-12-18T07:50:00Z").toEpochMilli());
        verify(r.code==3&&r.humidity==86&&r.temperature==4.5f,"Berlin response");
        verify(Weather.value(p,13)==null,"no city");
        p.edit().putString("city","Berlin").apply();
        Weather.store(p,atCurrentTime(r.code,r.humidity,r.temperature),"Berlin DE");
        verify("4.5".equals(Weather.value(p,13))&&"86".equals(Weather.value(p,14))&&Weather.value(p,12)!=null,"all readings");
    }
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle result=new Bundle();int code=Activity.RESULT_CANCELED;
        Context c=getTargetContext();SharedPreferences p=Weather.prefs(c);
        File saved=new File(c.getFilesDir(),"dash-pet"),temp=null;boolean own=false;
        try{
            verify(Build.HARDWARE.startsWith("ranchu")&&"cn.cellfloat.monitor.preview2".equals(c.getPackageName()),"AVD preview only");
            verify(!saved.exists()&&p.getAll().isEmpty(),"fresh dashboard only");
            own=true;weather(p);
            temp=File.createTempFile("check",".gif",c.getCacheDir());fixture(temp);Uri uri=Uri.fromFile(temp);
            PanelEditor a=(PanelEditor)startActivitySync(new Intent(c,PanelEditor.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            screen=a;
            await("editor",()->a.visible&&a.wide&&a.stage.w>0);
            main(()->{
                for(int i=12;i<=14;i++)a.show(i,true);
                a.onActivityResult(501,Activity.RESULT_OK,new Intent().setData(uri));
            });
            await("import",()->a.stage.avatar!=null&&a.stage.boxes[15]!=null);
            main(()->{
                frames(a.stage.avatar);
                verify(saved.isFile()&&p.getInt("pet",-1)==4,"GIF saved");
                verify((a.stage.activeMask&0x7000)==0x7000,"weather on screen");
                Weather.store(p,atCurrentTime(null,null,0),"Berlin DE");a.stage.invalidate();
            });
            await("only temperature remains",()->(a.stage.activeMask&0x7000)==0x2000);
            verify("0.0".equals(Weather.value(p,13))&&Weather.value(p,14)==null&&Weather.value(p,12)==null,"zero preserved");
            p.edit().putLong("at",System.currentTimeMillis()-91*60000L).apply();
            verify(Weather.value(p,13)==null,"expired");
            p.edit().remove("city").apply();
            try(FileOutputStream out=new FileOutputStream(temp)){out.write(1);}
            try{a.decode(temp,true);throw new AssertionError("bad file accepted");}
            catch(IOException expected){verify(saved.length()>1,"invalid image rejected");}
            main(a::finish);await("closed",a::isDestroyed);
            Dashboard b=(Dashboard)startActivitySync(new Intent(c,Dashboard.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            screen=b;
            await("reload",()->b.visible&&b.stage.avatar!=null&&b.stage.boxes[15]!=null);
            main(()->{frames(b.stage.avatar);verify((b.stage.activeMask&0x7000)==0,"weather hidden");b.finish();});
            // Android schedules destruction separately. Check exit and stopped UI work.
            await("dashboard exited",()->b.isFinishing()&&!b.visible&&!b.hasWindowFocus());
            if(Build.VERSION.SDK_INT>=29)
                main(()->verify(!b.ui.hasCallbacks(b.tick),"no dashboard updates after exit"));
            result.putString("stream","\n"+checks+" Android dashboard checks passed\n");code=Activity.RESULT_OK;
        }catch(Throwable t){result.putString("stream",android.util.Log.getStackTraceString(t));}
        finally{
            if(screen!=null&&!screen.isFinishing())main(screen::finish);
            if(temp!=null)temp.delete();
            if(own){saved.delete();p.edit().clear().commit();}
            finish(code,result);
        }
    }
}
