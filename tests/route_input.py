"""Local conversion for a test GPX or FIT file. No uploading or retained track in the source package."""
import datetime, math, sys
from xml.etree import ElementTree
def source(path):
    if path.lower().endswith('.fit'):
        import fitdecode
        with fitdecode.FitReader(path) as f:
            for m in f:
                if m.frame_type!=fitdecode.FIT_FRAME_DATA or m.name!='record':continue
                fields={v.name:v.value for v in m.fields}
                if any(fields.get(k) is None for k in ('timestamp','position_lat','position_long')):continue
                yield (fields['timestamp'],fields['position_lat']*180/2**31,fields['position_long']*180/2**31,
                    fields.get('enhanced_speed',fields.get('speed')),fields.get('distance'))
    else:
        for pt in ElementTree.parse(path).iterfind('.//{*}trkpt'):
            value=pt.findtext('{*}time')
            if value:
                yield datetime.datetime.fromisoformat(value.replace('Z','+00:00')),float(pt.get('lat')),float(pt.get('lon')),None,None
def metres(a,b):
    x1,y1,x2,y2=map(math.radians,(*a,*b))
    return 6371008.8*math.hypot(x2-x1,(y2-y1)*math.cos((x1+x2)/2))
if __name__=='__main__':
    last=None;total=0;first=None;base=None;counter=None
    for time,lat,lon,speed,counter in source(sys.argv[1]):
        if first is None:first=time;base=counter
        delta=0
        if last is not None:
            delta=metres(last[1:],(lat,lon))
            total+=delta
            dt=(time-last[0]).total_seconds()
            if speed is None and dt>0:speed=delta/dt
        last=(time,lat,lon)
        print(round((time-first).total_seconds()*1000),lat,lon,'NaN' if speed is None else speed*3.6,5,sep='\t')
    print('Point distance %.3f km'%(total/1000),file=sys.stderr)
    if counter is not None and base is not None:print('Recorded device distance %.3f km'%((counter-base)/1000),file=sys.stderr)
