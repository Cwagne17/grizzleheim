"""Index only local Blockbench and Minecraft captures, never reference artwork."""
from pathlib import Path
from species import styles
import json

screens=Path('run/rpg/screenshots')
def screenshot(action):
    matches=list(screens.glob('rpg-*-'+action+'.png'))
    if not matches: raise FileNotFoundError(action)
    return '../'+str(max(matches,key=lambda p:p.stat().st_mtime))

families={}
for n in styles:
    family=next(k for k in ('bear','boar','wolf','raven','grendel','treant','spider') if k in n) if n!='polar_warrior' else 'bear'
    shots={'Minecraft':screenshot('cast-view-'+n)}
    for angle in ('angle','front','side','rear','strike'):
        path=Path(f'build/review/{n}-{angle}.png')
        if not path.is_file(): raise FileNotFoundError(path)
        shots[{'angle':'¾ view','strike':'Pose'}.get(angle,angle.title())]=f'review/{path.name}'
    if not any(k in n for k in ('civilian','elder','merchant')):
        shots['Action']=screenshot('cast-pose-'+n)
    if family in ('wolf','raven','treant','grendel'):
        before=next(Path('build/previous/screenshots').glob('rpg-*-cast-view-'+n+'.png'),None)
        if before: shots['Phase 4']=str(before.relative_to('build'))
        shots['Guard']=screenshot('cast-guard')
    families.setdefault(family,{})[n]=shots

campaign={label:screenshot(action) for label,action in [
    ('The East Watch','ftbquests-open_book'),('The fire circle','cast-check-before'),
    ('Yrsa in the hall','cast-check-chief'),('Fen at market','cast-check-shop'),
    ('East road patrol','cast-check-road'),('Pier delivery','cast-check-timber'),
    ('Forest lookout','cast-check-lookout')]}
routes={}
for i,name in enumerate(['Bloodtusk Encampment','Stonefang Stronghold','Fanghold Citadel','Forgotten Sanctuary','Obsidian Spire','Frozen Throne']):
    views={}
    for action,title in [('sky','Overview'),('cross','Arrival'),('cart','Clue'),('village','Guide'),('camp','Camp'),('gate','Approach'),('shrine','Copper'),('hall','Arena'),('win','Victory')]:
        if action=='shrine' and i!=3: continue
        try: views[title]=screenshot(f'cast-check-{i}_{action}')
        except FileNotFoundError: pass
    if views: routes[name]=views
page='''<!doctype html><html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Northguard • Field guide</title>
<style>
*{box-sizing:border-box}body{background:#0e1d1d;color:#f1ecdc;margin:0;font:16px system-ui}
main,header{margin:auto;width:min(92%,1250px)}header{padding:54px 0 22px}
h1,h2{font:normal clamp(32px,5vw,70px) Georgia;margin:12px 0}h2{font-size:36px}
p{color:#bbcac0;line-height:1.6}small{letter-spacing:.16em;text-transform:uppercase;color:#e3ba76}
nav{position:sticky;top:0;z-index:1;padding:14px 4%;background:#152c2b;border-block:1px solid #40514c;white-space:nowrap;overflow:auto}
a,button{color:inherit}nav a{margin-right:24px;text-decoration:none}nav a:hover{color:#e3ba76}
section{scroll-margin-top:76px;margin:48px 0}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,460px),1fr));gap:26px}
article{background:#19312f;padding:16px;border-radius:8px}h3{font-weight:500;margin:2px 0 12px}
img{width:100%;display:block;aspect-ratio:16/9;object-fit:contain;background:radial-gradient(#46716b,#142625)}
button{font:13px system-ui;border:0;border-radius:4px;padding:7px 9px;margin:10px 4px 0 0;background:#102120;cursor:pointer}
button[aria-pressed=true]{background:#e3ba76;color:#132220}code{display:block;margin-top:14px;color:#aac8bb}
</style>
<header><small>Grizzleheim &nbsp; / &nbsp; Phase 5 · Development review</small><h1>Northguard field guide</h1>
<p>Chronicles of Grizzleheim · Seven chapters · Staged encounters<br>
Select an angle to compare the editable rig with its live render. Open any image at full size.</p></header>
<nav></nav><main></main>
<script>
const families=FAMILIES, campaign=CAMPAIGN;
function section(id,label){
 const el=document.createElement('section'); el.id=id;
 document.querySelector('nav').insertAdjacentHTML('beforeend','<a href="#'+id+'">'+label+'</a>');
 el.innerHTML='<h2>'+label+'</h2><div class="grid"></div>';document.querySelector('main').append(el);
 return el.lastElementChild;
}
function card(parent,label,shots,cmd){
 const el=document.createElement('article');parent.append(el);
 el.innerHTML='<h3>'+label+'</h3><a target="_blank"><img loading="lazy"></a><div></div>';
 const img=el.querySelector('img');
 for(const [name,path] of Object.entries(shots)){
  const btn=document.createElement('button');btn.textContent=name;
  btn.onclick=()=>{img.src=path;img.alt=label+' · '+name;img.parentNode.href=path;
  el.querySelectorAll('button').forEach(b=>b.setAttribute('aria-pressed',String(b===btn)))};
  el.lastElementChild.append(btn);
 }
 el.querySelector('button').click();
 if(cmd)el.insertAdjacentHTML('beforeend','<code>'+cmd+'</code>');
}
for(const [id,actors] of Object.entries(families)){
 const grid=section(id, id==='wolf'?'Wolves':id[0].toUpperCase()+id.slice(1)+'s');
 if(id==='bear')card(grid,'Bear Guard · approved',{'Minecraft':'GUARD'},'/cast guard');
 for(const [key,shots] of Object.entries(actors))
  card(grid,key.split('_').map(s=>s[0].toUpperCase()+s.slice(1)).join(' '),shots,'/cast view '+key);
}
const atlas=section('atlas','The six roads');
atlas.insertAdjacentHTML('beforebegin','<p>North is up · Each step is 4,096 blocks · Every road returns through Northguard</p><div style="display:grid;grid-template-columns:repeat(3,1fr);gap:2px;background:#84683c;text-align:center;padding:2px;margin-bottom:24px">'+['5 Ravenscar','2 Vigrid Roughland','6 Wintertusk','1 Savarstaad Pass','✦ Northguard','Waystone','4 Nidavellir','3 Mirkholm Keep','Open void'].map(t=>'<div style="background:#163534;padding:18px 3px">'+t+'</div>').join('')+'</div>');
for(const [name,shots] of Object.entries(ROUTES))card(atlas,name,shots);
const grid=section('campaign','Campaign');
for(const [name,path] of Object.entries(campaign))card(grid,name,{Minecraft:path});
</script></html>'''
Path('build/field-guide.html').write_text(page.replace('ROUTES',json.dumps(routes)).replace('FAMILIES',json.dumps(families)).replace('CAMPAIGN',json.dumps(campaign)).replace('GUARD',screenshot('cast-guard')))
