package cn.cellfloat.monitor;

import java.util.*;

final class TraceData {
    final long[] at;
    final float[][] v;
    int count;
    TraceData(int n,int channels){at=new long[n];v=new float[channels][n];}
    static TraceData read(String raw,long start,long end){
        String[] rows=raw.split(";");
        TraceData data=new TraceData(rows.length,6);
        for(String row:rows){
            String[] p=row.split(",");
            if(p.length<4)continue;
            long time;
            try{time=Long.parseLong(p[0]);}catch(NumberFormatException bad){continue;}
            if(time<=0||time<start||time>end)continue;
            int n=data.count++;
            data.at[n]=time;
            for(int i=0;i<3;i++){
                float val=Float.NaN;
                try{val=Float.parseFloat(p[i+1])/(i==2?1:1000f);}catch(NumberFormatException ignored){}
                data.v[i][n]=Float.isFinite(val)?val:Float.NaN;
            }
            // Legacy column 3 is the peak, never a mean.
            data.v[2][n]=optional(p,6,-50,150);
            data.v[4][n]=optional(p,4,0,180);
            data.v[5][n]=optional(p,5,0,6000);
            data.v[3][n]=data.v[0][n]*data.v[1][n];
        }
        // A corrected wall clock can move backwards between two connections.
        for(int i=1;i<data.count;i++){
            for(int j=i;j>0&&data.at[j]<data.at[j-1];j--){
                long t=data.at[j];data.at[j]=data.at[j-1];data.at[j-1]=t;
                for(float[] channel:data.v){
                    float f=channel[j];channel[j]=channel[j-1];channel[j-1]=f;
                }
            }
        }
        return data;
    }
    static float optional(String[] row,int i,int low,int high){
        if(row.length>i)try{
            float v=Float.parseFloat(row[i]);if(v>=low&&v<=high)return v;
        }catch(NumberFormatException ignored){}
        return Float.NaN;
    }
    boolean available(int channel){
        for(int i=0;i<count;i++)if(Float.isFinite(v[channel][i]))return true;
        return false;
    }
    boolean join(int i,long gap){
        return i>0&&at[i]>at[i-1]&&at[i]-at[i-1]<=gap;
    }
    int nearest(long time){
        int best=-1;
        for(int i=0;i<count;i++)if(best<0||Math.abs(at[i]-time)<Math.abs(at[best]-time))best=i;
        return best;
    }
    static ArrayList<RideMeter> trips(String raw,long since,int sort){
        ArrayList<RideMeter> list=new ArrayList<>();
        for(String line:raw.split(";")){
            try{
                RideMeter r=RideMeter.parse(line);
                if(r.start>=since&&r.ms>0&&r.km>0&&Double.isFinite(r.km))list.add(r);
            }catch(RuntimeException ignored){}
        }
        list.sort((a,b)->sort==1?Double.compare(b.km,a.km):sort==2?Double.compare(b.avg(),a.avg()):Long.compare(b.start,a.start));
        return list;
    }
}
