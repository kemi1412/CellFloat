"""Run from repository root with system Python, GdkPixbuf and librsvg."""
import random,math,gi
gi.require_version('GdkPixbuf','2.0')
from gi.repository import GdkPixbuf
from pathlib import Path
def add(s):out.append(s)
def grad(key,colors,angle='0'):
 add(f'<linearGradient id="{key}" x2="0" y2="1" gradientTransform="rotate({angle},.5,.5)">')
 for j,c in enumerate(colors.split()):
  add(f'<stop offset="{j/(len(colors.split())-1)}" stop-color="#{c[:6]}" stop-opacity="{int(c[6:] or "ff",16)/255}"/>')
 add('</linearGradient>')
def fill(c):return 'url(#'+c[1:]+')' if c.startswith('@') else '#'+c
def path(c,d,a=1):add(f'<path fill="{fill(c)}" opacity="{a}" d="{d}"/>')
def circle(x,y,r,c,a=1):add(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill(c)}" opacity="{a}"/>')
def start(i,colors):
 global out
 random.seed(i);out=['<svg xmlns="http://www.w3.org/2000/svg" width="1600" height="1000" viewBox="0 0 800 500">']
 grad('sky',colors);path('@sky','M0 0H800V500H0Z')
def save(name):
 add('</svg>');f=Path('art/'+name+'.svg');f.write_text('\n'.join(out))
 GdkPixbuf.Pixbuf.new_from_file(str(f)).savev('res/drawable-nodpi/'+name+'.png','png',[],[])
r=random.randint
def sun(x,y,size,c):
 for scale in (1.8,1.45,1.2):circle(x,y,size*scale,c,.065)
 circle(x,y,size,c)
def stars():
 for _ in range(145):circle(r(0,800),r(0,270),r(3,13)/10,'fffade',r(30,95)/100)
 for x,y in [(195,155),(532,98),(640,200),(350,84),(89,65)]:
  path('fffddc',f'M{x} {y-7}l1 6 5 1-5 1-1 6-1-6-5-1 5-1Z')
def birds(x,y):
 for a,b,k in [(x,y,1),(x+28,y-15,.7),(x-26,y+6,.53)]:
  add(f'<path transform="translate({a} {b}) scale({k})" d="M-14 -5 Q-5 -5 0 2 Q4 -7 14 -8 Q6 -5 0 6 Q-5 -1 -14 -5" fill="#392d49"/>')
def water(y,colors,x,c):
 grad('sea',colors);path('@sea',f'M0 {y}H800V500H0Z')
 for _ in range(145):
  u,v=r(0,800),r(y,494);path(c,f'M{u} {v}l{r(8,84)} -1 -6 2Z',.19)
 for j in range(45):
  v=y+j*4;w=r(12,55);u=x+r(-26,26)-w//2
  path(c,f'M{u} {v}h{w}l-5 2h-{w}Z',.65-j*.012)
def ridge(c,y,h,step=36):
 path(c,'M-5 510'+''.join(f'L{x} {y+r(-h,h)+int(math.sin(x/74)*h)}' for x in range(-5,880,step))+'V510Z')
start(1,'57438c db627b ffaa65 fff4ad')
sun(449,235,66,'fff2af')
path('b95267','M0 245L90 252 187 233 266 271 330 280H0ZM800 193L702 219 636 254 556 277H800Z')
water(271,'ffab69 cc6072 492c62',449,'fff7b3')
birds(335,169)
path('352745','M0 285Q142 262 233 310L311 324 266 333 0 342ZM800 277L685 302 603 354 508 373 800 410Z')
path('1c203b','M0 329Q180 352 240 391T611 428L800 361V500H0Z')
path('30213f','M511 300h47l-8 8h-30ZM537 297v-52l-22 52ZM540 256v41h15Z')
save('coast')
start(2,'0d123e 15336b 3296a4 8be4c1');stars()
grad('a','6af7d200 56ffd99a 6bffe8ee 87bcff00')
grad('b','b16dff00 6b83ff88 68f9ff66 b1f6ff00')
path('@a','M-50 -100Q126 160 360 23T850 44V162C520 -32 408 398 -50 112Z')
path('@b','M-20 -20Q300 264 496 81T850 91V212C560 55 280 409 -20 163Z')
ridge('316184',300,37)
for x,y,k in [(210,223,.8),(533,194,1),(394,160,1.27),(42,227,1),(757,178,1.2)]:
 add(f'<g transform="translate({x} {y}) scale({k})">')
 path('538bb7','M-161 164L-84 85 -67 78 0 0 52 62 70 68 154 164Z')
 path('20375e','M0 0L52 62 70 68 154 164H-55L-18 100 -28 79Z')
 path('d6fbff','M-72 80L0 0 52 62 70 68 88 90 29 61 15 42 21 72 0 45 -33 97 -20 52Z')
 add('</g>')
ridge('122d4e',365,24);ridge('091e38',420,29)
for x in range(0,800,8):
 y=r(360,426);k=r(10,40)
 path('091e38',f'M{x} {y-k}l10 {k+35}h-20Z')
save('aurora')
start(3,'3b918b 94d6bb fce8bb fef2d2');sun(391,176,46,'ffedbf');birds(490,149)
for j,(c,y) in enumerate([('72afa1',246),('438e87',297),('206769',355),('0d434c',422)]):
 grad('m'+str(j),c+' '+('d5ebc9' if j<3 else '092f3a'))
 x=-80;d=f'M{x} 510V{y}'
 while x<830:
  width=r(66,176);peak=x+int(width*r(24,76)/100)
  top=y-r(24,119)+(54 if 290<peak<480 else 0)
  d+=f' C{x+28} {y-14} {peak-23} {top} {peak} {top} S{x+width-25} {y+18} {x+width} {y}'
  x+=width
 path('@m'+str(j),d+'V510Z')
 if j<3:
  for _ in range(9):
   x=r(-200,670);v=y+r(18,45);path('fff7d8',f'M{x} {v}q88 -12 269 0q-127 5-269 0',.42)
save('mist')
start(4,'8678b6 f5abd1 ffe1cf fff1ca');sun(499,190,48,'fff7da')
path('af88ae','M0 299L261 258 404 151 558 251 800 276V350H0Z')
path('fff1e9','M329 207L404 151 482 202 443 191 454 204 412 186 395 204 393 188Z')
ridge('886591',288,15);water(304,'ffd1ce ce95bd 705e92',495,'fff2d9')
for flip in [0,1]:
 add('<g transform="translate(800 30) scale(-1 1)">' if flip else '<g>')
 path('442741','M0 493Q49 295 36 185L8 57 49 112 153 74 277 107 159 93 71 138 103 209 211 171 136 213 85 265 91 457Z')
 for _ in range(260):
  x=r(-15,301);y=r(-10,142)+x//9
  circle(x,y,r(4,25),random.choice(['e47a9e','ffb4c3','ffd6d9','ff91b1']))
 add('</g>')
for _ in range(70):
 x,y=r(0,800),r(154,444);path('fff1ef',f'M{x} {y}q8 -7 9 -3q-7 9-9 3',.8)
path('56365a','M0 426Q128 388 275 474T800 401V500H0Z')
save('sakura')
start(5,'101638 433871 b75c78 f6a460');stars()
circle(422,163,52,'fff2be');circle(443,147,48,'423971')
path('d88b66','M0 335Q257 192 478 307T800 224V500H0Z')
path('a9505a','M0 335Q238 243 332 311T800 224V500H0Z')
path('f29d68','M0 277C369 487 440 227 800 299V500H0Z')
path('853653','M0 306C369 487 490 226 800 299Q537 276 424 500H0Z')
path('49264b','M0 352Q211 322 432 411T800 378V500H0Z')
path('251e41','M0 466Q231 500 577 388L800 343V500H0Z')
save('dunes')
start(6,'171336 49418d ef6998 42a6c1');sun(472,213,60,'ffa6a3')
for j,c in enumerate(['655188','302e61','171e44']):
 for x in range(-20,820,34):
  h=r(180+j*33,300+j*14);w=r(22,52)
  path(c,f'M{x} 400V{h}h{w}V400Z')
  for v in range(h+8,365,11):
   if r(0,1):path(random.choice(['ffa48e','68dae7']),f'M{x+5} {v}h{r(3,17)}v2h-17Z',.78)
water(362,'522f6d 152246 0e1631',406,'77e3fc')
for _ in range(130):
 x,y=r(0,800),r(0,490);path('c4eaff',f'M{x} {y}l-9 19 1 -6Z',.24)
save('metro')
