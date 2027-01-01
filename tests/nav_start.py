# Static integration guards; no device or binder involved.
from pathlib import Path
src=lambda n: Path('src/'+n+'.java').read_text()
l=src('NavLab'); e=src('NavEngine'); a=src('NavAccess')
checks={'permission label': '已授权' not in src('NavGrant').split('READY("')[1].split('"')[0] and '授权成功' not in e and '已授权 ·' not in a,
'panel order': 'a.panels.addView(a.lab,a.panels.indexOfChild(a.panels.effects)' in l and 'setTranslationZ(enabled?-1f:0f)' in l and 'lab.cut(c)' in src('RideFX') and 'lab.cut(c)' in src('Dashboard'),
'explicit controls': 'showTools()' not in l.split('if(enhanced)screen.setOnTouchListener')[1].split('postDelayed(timeout')[0],
'black frame gate': 'screen.getBitmap(' in l and 'NavPixels.visible' in l and 'engine.frame=true' in l,
'progress': 'panel.loading' in e and 'loading.setVisibility(GONE)' in l}
print(checks);assert all(checks.values())
