const fs=require('fs'),sharp=require('sharp');
const marks=fs.readFileSync('src/Marks.java','utf8');
const read=(key)=>[...marks.split(key+'={')[1].split('};')[0].matchAll(/"([^"]+)"/g)].map(t=>t[1]);
const icons=read('icons'),shapes=read('shapes'),layers=read('ridge');
const c=marks.split('colors={')[1].split('};')[0].match(/0xff\w{6}/g).map(k=>'#'+k.slice(4));
let defs='',s='';
function grad(id,a,b){defs+='<linearGradient id="'+id+'" x1="0" y1="0" x2="1" y2="1"><stop stop-color="'+a+'"/><stop offset="1" stop-color="'+b+'"/></linearGradient>'}
const W='#eff8ff',M='#a6b7cf',A='#8affd2',I='#89dfed';
grad('bg','#163047','#0b1526');grad('card','#152337','#101927');grad('btn','#213651','#182b43');grad('action','#047e89','#1653a4');grad('dock','#2d4968','#0b213a');grad('pill','#52738e','#21415d');grad('selected','#245966','#1b3d57');
defs+='<linearGradient id="sky" x2="0" y2="1"><stop stop-color="#101c43"/><stop offset=".32" stop-color="#2056a1"/><stop offset=".53" stop-color="#66e5ef"/><stop offset=".73" stop-color="#0e506c"/><stop offset="1" stop-color="#05132a"/></linearGradient><radialGradient id="halo"><stop stop-color="#b4ffff" stop-opacity=".8"/><stop offset="1" stop-color="#a4fbff" stop-opacity="0"/></radialGradient><linearGradient id="shade"><stop stop-color="#091530" stop-opacity=".94"/><stop offset=".5" stop-color="#0c2046" stop-opacity=".61"/><stop offset="1" stop-color="#071a36" stop-opacity="0"/></linearGradient><clipPath id="clip"><rect width="360" height="216" rx="28"/></clipPath>';
function box(x,y,w,h,r,fill,opacity=0){s+='<rect x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'" rx="'+r+'" fill="'+(fill[0]=='#'?fill:'url(#'+fill+')')+'" stroke="white" stroke-opacity="'+opacity+'"/>'}
function text(label,x,y,size=16,color=W,weight=400,center=false){
s+='<text x="'+x+'" y="'+(y+.34*size)+'" font-family="DejaVu Sans, Noto Sans CJK SC" font-size="'+size+'" font-weight="'+weight+'" fill="'+color+'" text-anchor="'+(center?'middle':'start')+'">'+label+'</text>'}
function icon(id,x,y,d,color=I){s+='<path d="'+icons[id]+'" transform="translate('+(x-d/2)+' '+(y-d/2)+') scale('+d/24+')" fill="none" stroke-width="1.85" stroke-linejoin="round" stroke-linecap="round" stroke="'+color+'"/>'}
function outline(id,x,y,d){s+='<path d="'+shapes[id]+'" transform="translate('+(x-d/2)+' '+(y-d/2)+') scale('+d/100+')" fill="#13354b" stroke="#86f4df" stroke-width="1.8"/>'}
function toggle(x,y,on){box(x-20,y-8,40,16,8,on?'#216863':'#465577');box(x+(on?0:-21),y-10.5,21,21,10.5,on?'#54dcd5':'#b0bed1')}
function card(y,h){box(17,y,356,h,24,'card',.1)}
function title(t,x,y,size){text(t,x,y,size,W,700)}
function mid(t,x,y,size,color){text(t,x,y,size,color,500,true)}
function button(label,x,y,w,main=false){box(x,y,w,46,16,main?'action':'btn',.1);mid(label,x+w/2,y+23,14,main?W:A)}
function link(label,y,id){icon(id,46,y,23);title(label,71,y,16);icon(12,347,y,15,M)}
function page(n){s+='<g transform="translate('+(36+414*n)+' 97)">';box(0,0,390,854,34,'#070d17',.2)}
function dock(selected){let y=772;box(16,y,358,68,34,'dock',.32);box(21+selected*69.6,y+5,69.6,58,29,'pill',.19);['首页','设备','浮窗','仪表','我的'].forEach((label,n)=>{let x=55.8+n*69.6;icon(n,x,y+24,25,W);mid(label,x,y+48,12,W)});s+='</g>'}
box(0,0,1290,992,0,'bg');title('BMS Float',37,51,28);text('0.7.0',222,51,17,A);text('界面设计预览    /    示例读数',1036,51,16,M);
page(0);title('BMS Float',18,45,28);box(277,24,96,42,21,'btn',.1);icon(7,303,45,20);title('天气',321,45,14);
s+='<g transform="translate(17 85) scale(.989 .991)" clip-path="url(#clip)">';box(0,0,360,216,0,'sky');box(184,5,142,142,0,'halo');box(234,55,42,42,21,'#ebffff');layers.forEach((p,i)=>{s+='<path d="'+p+'" fill="'+c[i]+'"/>'});box(0,0,252,216,0,'shade');for(let i=0;i<26;i++)box(131+i*37%155,i*i*11%67,1+i%3*.28,1+i%3*.28,1,W);s+='</g>';
title('悬浮窗',38,125,24);toggle(329,125,false);text('可独立使用，无需连接保护板',38,161,14,'#d8eeff');box(38,233,158,49,25,'dock',.3);icon(3,65,257,23,A);title('全屏仪表',87,257,16);icon(8,173,257,18,W);
card(313,151);link('保护板',347,1);text('等待连接',34,382,14,M);button('连接设备',34,401,157,true);button('体验演示数据',199,401,157);
title('常用工具',17,502,19);card(530,176);link('骑行定位',563,9);link('权限中心',618,10);link('使用指南',673,11);[590,645].forEach(y=>box(34,y,322,.8,0,'#29394a'));dock(0);
page(1);title('悬浮窗',18,43,30);card(79,151);title('开启悬浮窗',34,119,18);toggle(334,119,true);
text('缺项自动收拢，读数恢复后回到原位。',34,158,13,M);icon(5,46,194,22,A);title('悬浮锁',67,194,16);text('可移动',287,194,13,M);icon(12,347,194,15,M);
card(244,461);title('形状与边框',34,278,17);s+='<g transform="rotate(90 347 278)">';icon(12,347,278,18,M);s+='</g>';
box(34,313,90,90,22,'#0a1929');outline(0,79,358,82);mid('GPS速度',79,339,11,A);mid('32.6',79,358,19,A);mid('km/h',79,378,11,A);
title('圆形',140,344,17);text('样式预览 · 默认外观',140,372,13,M);
box(34,417,64,65,15,'selected',.12);['圆形','椭圆形','爱心','五角星','正方形'].forEach((t,i)=>{let x=66.2+64.4*i;outline(i,x,440,31);mid(t,x,468,11,W)});
text('显示边框',34,516);toggle(334,516,true);text('显示底色和图片',34,564);toggle(334,564,true);
text('同时关闭两项即可只留文字。',34,605,13,M);button('统一应用到 11 项',34,631,322);card(719,67);title('信息与文字',34,749,17);icon(12,347,749,18,M);dock(2);
page(2);title('仪表',18,43,30);card(79,168);button('进入全屏仪表  →',34,96,322,true);button('编辑布局与预览',34,150,322);
text('进入仪表会收起浮窗，长按空白处可切回。',34,220,13,M);card(261,374);title('仪表主题',34,292,18);text('使用竖屏',34,332);toggle(334,332,false);
let cluster=fs.readFileSync('src/Cluster.java','utf8');let colors=key=>cluster.split('int[] '+key+'={')[1].split('};')[0].match(/0xff\w{6}/g).map(k=>'#'+k.slice(4));
const base=colors('base'),accent=colors('accent'),glow=colors('glow');
['极光环轨','赤焰竞速','冰川日光','紫电脉冲','深海双翼','赛道横尺','落日弧光','静夜数字'].forEach((t,i)=>{
let x=34+166*(i%2),y=366+Math.floor(i/2)*65;grad('t'+i,glow[i],base[i]);box(x,y,156,56,17,'t'+i,.16);
if(!i)s+='<rect x="34" y="366" width="156" height="56" rx="17" stroke="'+accent[i]+'" stroke-width="2" fill="none"/>';
icon(13+i,x+46,y+28,27,accent[i]);text(t,x+98,y+28,14,i==2?'#12293b':W,700,true)});
card(649,66);link('设置仪表天气',682,7);dock(3);
const svg='<svg xmlns="http://www.w3.org/2000/svg" width="2580" height="1984" viewBox="0 0 1290 992"><defs>'+defs+'</defs>'+s+'</svg>';
sharp(Buffer.from(svg)).png().toFile(process.argv[2]||'BMS-Float-0.7.0-preview.png');
