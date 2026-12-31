"""Compile original SVG stickers and an optional catalog using the project SVG renderer."""
from pathlib import Path
import sys,gi
gi.require_version("GdkPixbuf","2.0")
from gi.repository import GdkPixbuf
names="橘子狐 曲奇犬 云朵考拉 桃桃猪 奶糖虎 向阳狮 牧场小牛 榛果鹿 栗子小熊猫 豹豹糖 蓝冰企鹅 布丁鸡 青团蛙 雪团海豹 奶茶水獭 夜星鸮 松果刺猬 绒球羊 甜杏松鼠 泡泡六角螈".split()
def render(path,target):
    GdkPixbuf.Pixbuf.new_from_file(str(path)).savev(str(target),"png",[],[])
catalog=['<svg xmlns="http://www.w3.org/2000/svg" width="1100" height="920"><rect width="1100" height="920" fill="#0a1527"/><text x="50" y="57" fill="#98f3df" font-family="Noto Sans CJK SC" font-size="28">CellFloat   /   骑行伙伴     +20</text>']
for i,label in enumerate(names):
    file=Path(f'art/pal{i}.svg')
    render(file,f'res/drawable-nodpi/pal{i}.png')
    shape=file.read_text().split('>',1)[1].split('</svg>')[0]
    catalog.append(f'<g transform="translate({36+i%5*208} {90+i//5*204})"><rect x="4" y="0" rx="26" width="184" height="190" fill="#182c43"/><g transform="translate(21 3) scale(1.5)">{shape}</g><text x="96" y="172" text-anchor="middle" font-size="20" fill="#eaffff" font-family="Noto Sans CJK SC">{label}</text></g>')
if len(sys.argv)>1:
    import tempfile
    with tempfile.NamedTemporaryFile(suffix='.svg',mode='w') as tmp:
        tmp.write(''.join(catalog)+'</svg>')
        tmp.flush()
        render(tmp.name,sys.argv[1])
