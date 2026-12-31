"""python3 tools/pack_whale.py path/to/assets/webm (FFmpeg with libvpx, Pillow)."""
import sys,subprocess,io,struct,concurrent.futures
from pathlib import Path
from PIL import Image
out=Path('assets/whale')
out.mkdir(parents=True,exist_ok=True)
files=sorted(Path(sys.argv[1]).glob('*.webm'))
def pack(item):
    i,f=item
    raw=subprocess.check_output(['ffmpeg','-loglevel','error','-threads','1','-c:v','libvpx-vp9','-i',str(f),'-vf','fps=12,scale=384:216:flags=bicubic,format=rgba','-threads','1','-f','rawvideo','-'])
    size=384*216*4
    assert raw and len(raw)%size==0
    frames=[Image.frombytes('RGBA',(384,216),raw[j:j+size]) for j in range(0,len(raw),size)]
    rects=[r for im in frames if (r:=im.getchannel('A').point(lambda v:255 if v>25 else 0).getbbox())]
    edge=min(384,max(216,2*max(192-min(r[0] for r in rects),max(r[2] for r in rects)-192)+4))
    with (out/f'{i}.bin').open('wb') as b:
        b.write(struct.pack('>HH',len(frames),edge))
        for j,im in enumerate(frames):
            rect=im.getbbox() or (0,0,1,1)
            buf=io.BytesIO()
            im.crop(rect).save(buf,'WEBP',quality=79,method=2)
            data=buf.getvalue()
            b.write(struct.pack('>HHI',*rect[:2],len(data))+data)
            if j==len(frames)//2:
                im.crop((192-edge//2,0,192+edge//2,216)).save(out/f'{i}.webp',quality=82)
    print(i,f.stem,len(frames),edge,flush=True)
(out/'list.txt').write_text(''.join(f.stem+'\n' for f in files))
with concurrent.futures.ThreadPoolExecutor(2) as pool:list(pool.map(pack,enumerate(files)))
