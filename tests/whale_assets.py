"""Verify every frame and its offset with Pillow."""
from pathlib import Path
from PIL import Image
import io,struct
root=Path('assets/whale')
names=(root/'list.txt').read_text().splitlines()
assert len(names)==len(set(names))==100
assert names[51]=='待机呼吸休闲' and names[91]=='被鼠标拖拽悬空反馈'
assert all(n.startswith('点击回应-') for n in names[70:75])
frames=0
for i in range(100):
    with (root/f'{i}.bin').open('rb') as f:
        count,width=struct.unpack('>HH',f.read(4))
        assert 0<count<=360 and 216<=width<=384
        assert Image.open(root/f'{i}.webp').size==(width,216)
        for j in range(count):
            x,y,length=struct.unpack('>HHI',f.read(8))
            image=Image.open(io.BytesIO(f.read(length)))
            image.load()
            assert x+image.width<=384 and y+image.height<=216
            assert image.mode=='RGBA',(i,j,image.mode)
            frames+=1
        assert not f.read(1)
print('Validated',frames,'alpha frames')
