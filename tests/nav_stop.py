# Exercise real callback bodies with a fake host; no Android device implied.
from pathlib import Path
import tempfile,subprocess

def body(cls, sig):
    s=Path('src/'+cls+'.java').read_text().split(sig,1)[1].split('{',1)[1]
    depth=1
    for i,c in enumerate(s):
        depth+=(c=='{')-(c=='}')
        if not depth:return s[:i]
    raise ValueError(sig)
stop=body('Dashboard','void onStop()').replace('super.onStop();','')
destroy=body('NavLab','boolean onSurfaceTextureDestroyed(')
with tempfile.TemporaryDirectory() as d:
    p=Path(d)/'Check.java'
    p.write_text('''class Check {
    Check lab=this,engine=this; boolean visible,resume=true,closed,ready=true,frame=true,finishing,compact=true,folded,paused;
    boolean isFinishing(){return finishing;} void pauseReadings(){} void close(){closed=true;} void release(){closed=true;}
    void suspendMap(){paused=true;} void detachMap(){}
    void stop(){'''+stop+'''} boolean destroy(){'''+destroy+'''}
    public static void main(String[] args){
        Check c=new Check(); c.stop(); if(c.closed)throw new AssertionError("Recents -> lab.close -> return Amap to main display");
        c.destroy(); if(c.closed)throw new AssertionError("Texture loss released display");
        c.finishing=true;c.stop();if(!c.closed)throw new AssertionError("finish leaked display");
        c=new Check();c.resume=false;c.compact=false;c.stop();if(!c.closed)throw new AssertionError("probe leaked display");
        System.out.println("Stop / texture loss / finish / non-resume callback checks passed");
    }}''')
    subprocess.run(['java',str(p)],check=True)
    click=Path('src/NavLab.java').read_text().split('closeIcon.setOnClickListener(v->')[1].split(');')[0]
    p.write_text('''class Check {
    Check engine=this,host=this,tools=this; boolean ready=true,closed,folded,paused,compact=true;
    int GONE=8,visibility;void setVisibility(int v){visibility=v;}void say(String s){}
    void suspendMap(){paused=true;}void close(){closed=true;}
    void fold(){'''+(body('NavLab','void fold()') if click=='fold()' else '')+'''}
    void tap(){'''+click+''';}
    public static void main(String[] args){Check c=new Check();c.tap();c.tap();
    if(c.closed||!c.folded||!c.paused||c.visibility!=8)throw new AssertionError("X must hide without END/restore");
    System.out.println("X hides without close PASS");}}''')
    subprocess.run(['java',str(p)],check=True)
