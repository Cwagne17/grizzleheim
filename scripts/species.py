"""Build deterministic Blockbench projects and GeckoLib exports from the guard rig conventions."""
import base64, copy, json, random, struct, uuid, zlib
from pathlib import Path

src = Path('art/blockbench/families')
assets = Path('src/main/resources/assets/grizzleheim')
guard = json.loads(Path('art/blockbench/bear_guard/bear_guard.bbmodel').read_text())
# hide, secondary fur, cloth, trim, metal, eyes
styles = {
 'bear_civilian':'804832 be8555 347261 e2b860 756858 28181b',
 'bear_merchant':'623928 a97447 963c35 eeba55 705044 25171a',
 'bear_chieftain':'4b3029 bd9169 214760 e3b443 71838c 171013',
 'polar_warrior':'dddace fdf6da 35629a 8edbde 627188 204259',
 'boar_barbarian':'89534a b47563 563339 d29646 68606a e7aa40',
 'boar_berserker':'572f32 994d44 a32326 f4ce76 464655 f04819',
 'wolf_civilian':'817569 d5c6ae 407070 e3bb76 506267 212026',
 'wolf_warrior':'41434e a09991 703836 e2aa53 57667a f3bb3a',
 'wolf_hunter':'755844 c7ab85 36513e b39b5e 546166 e6af50',
 'raven_elder':'222236 454566 4d2760 eac077 5f677b 91dadd',
 'raven_sorcerer':'18182a 313862 212a58 79cdd8 65578a bc7bfa',
 'grendel_ruffian':'365960 638a80 753b32 c58956 585056 d7ed49',
 'grendel_brute':'374254 647184 4d292c e7ac64 594f59 f7b541',
 'forest_treant':'684630 996337 396632 7fa843 3a522b f5bc46',
 'ancient_treant':'493627 745940 245956 b8a44b 3d6752 7dfacc',
 'forest_spider':'282638 544260 437467 e3a737 396352 f04e22',
 'cave_spider':'202335 344062 237981 8cdbcb 294857 8cfaff'
}
def png(palette):
    rng=random.Random(718)
    colors=[bytes.fromhex(c) for c in (palette+' 20191d f6e5bf 4e3427 895431 98a6ad e6e2d7').split()]
    data=bytearray()
    for y in range(128):
        data.append(0)
        for x in range(128):
            tile=(y//16)*8+x//16
            delta=rng.randrange(-9,10)+(8 if x%4==0 else -4)*int(tile in (0,1,8,9))
            if tile in (2,3,4,10):
                delta+=20 if y%16 in (0,14) else -22 if y%16 in (1,15) else (x%4-2)*3
            if tile==2 and (x+y)%8==0: delta+=9
            if 'treant' in model:
                if tile in (0,1,8):
                    delta+=(-21 if (x+y//7)%6==0 else 12 if x%6==2 else 0)
                if tile in (2,3):delta+=rng.choice([-26,-8,6,14])
            if 'raven' in model and tile==2 and (y+abs(x%8-4))%9==0:delta+=22
            data.extend(min(255,max(0,v+delta)) for v in colors[tile%len(colors)])
    def chunk(tag,b):
        return struct.pack('>I',len(b))+tag+b+struct.pack('>I',zlib.crc32(tag+b))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',128,128,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(data,9))+chunk(b'IEND',b'')

def uid(s):
    return str(uuid.uuid5(uuid.NAMESPACE_URL,'grizzleheim/'+model+'/'+s))

def joint(name,pivot,parent='body'):
    group=copy.deepcopy(guard['groups'][0])
    group.update(name=name,uuid=uid(name),origin=list(pivot))
    project['groups'].append(group)
    node=dict(uuid=uid(name),children=[])
    (nodes[parent] if parent else project['outliner']).append(node)
    nodes[name]=node['children']
    bones[name]=dict(name=name,pivot=[-pivot[0],*pivot[1:]],cubes=[])
    if parent: bones[name]['parent']=parent

def box(bone,label,x,y,z,w,h,d,material):
    # Center coordinates, matching the Blockbench editor.
    start=[round(c-s/2,3) for c,s in zip((x,y,z),(w,h,d))]
    end=[round(c+s/2,3) for c,s in zip((x,y,z),(w,h,d))]
    u,v=material%8*16,material//8*16
    e=copy.deepcopy(guard['elements'][0])
    ident=uid(str(len(project['elements'])))
    e.update(name=label,uuid=ident,to=end,faces={})
    e['from']=start
    uv={}
    for side in ('north','south','east','west','up','down'):
        e['faces'][side]=dict(uv=[u,v,u+16,v+16],texture=0)
        uv[side]=dict(uv=[u+16,v+16],uv_size=[-16,-16]) if side in ('up','down') else dict(uv=[u,v],uv_size=[16,16])
    project['elements'].append(e)
    nodes[bone].append(ident)
    bones[bone]['cubes'].append(dict(origin=[-end[0],*start[1:]],size=[w,h,d],uv=uv))

def torso():
    joint('body',(0,15,0),None)
    joint('head',(0,27,0))
    for sign,side in [(-1,'right'),(1,'left')]:
        joint(side+'_leg',(sign*4,13,0))
        joint(side+'_arm',(sign*7,25,0))
    joint('right_hand',(-9.5,12.4,0),'right_arm')
    joint('weapon',(-9.5,12.4,0),'right_hand')

def folk():
    torso()
    civilian='civilian' in model or 'merchant' in model or 'elder' in model
    wolf=model.startswith('wolf')
    boar=model.startswith('boar')
    troll=model.startswith('grendel')
    bear=not (wolf or boar or troll)
    w=10 if wolf else 15 if boar or troll else 13
    box('body','doublet',0,19,0,w,13,7,0 if boar or troll else 2)
    box('body','mantle',0,24,0,16,5,8,2 if civilian else 4)
    box('body','belt',0,15,0,w+1,2,8,8)
    box('body','knot',0,15,-4.3,3,2.5,1,3)
    box('body','scarf',0,26,0,14,2.6,9,1 if bear else 2)
    box('body','clasp',0,24,-4.6,2,3,1,3)
    box('body','apron',0,11,-3.9,8,6,.7,2)
    box('body','border',0,8.5,-4,8,1,1,3)
    if civilian or 'hunter' in model:
        box('body','satchel',w/2,14,-3,4,5,3,9)
        box('body','flap',w/2,15,-4.6,4,2,.5,8)
        for i in range(7): box('body','sash',4-i,23-i,-4.2,2,1.1,.55,8)
    if 'merchant' in model:
        box('body','pack',0,20,6,12,13,5,9)
        for i in (-4,4): box('body','binding',i,20,6,1,13.5,5.4,8)
        box('body','bedroll',0,27,6,14,3,4,2)
        box('head','cap',0,35,0,11,2,9,2)
    box('head','skull',0,30.5,-1 if troll else 0,11 if troll else 10,9,10 if troll else 8,0)
    reach=9 if wolf else 7 if boar or troll else 5.4
    box('head','muzzle',0,29,-(reach+3)/2,5 if wolf else 7,3.6,reach-1,1)
    box('head','jaw',0,27,-5,8 if troll else 5,1.5,5,0)
    if not troll: box('head','nose',0,29.6,-reach-1.1,5 if boar else 3.4,3 if boar else 1.5,1.4,1 if boar else 6)
    if 'chieftain' in model or 'warrior' in model:
        box('head','circlet',0,34.4,0,11,2,8.7,3 if bear else 4)
        box('head','jewel',0,34,-4.6,2,3,1,3)
        box('body','cloak',0,18,4.8,13,17,1,2)
    if boar or wolf:
        joint('tail',(0,14,3))
        box('tail','tail',0,12,6,3,5,6,0)
        box('tail','brush',0,10,10,4,6,5,1)
        if wolf: box('tail','tip',0,7,13,3,4,4,7)
    for sign,side in [(-1,'right'),(1,'left')]:
        leg,arm=side+'_leg',side+'_arm'
        box(leg,'leg',sign*3.6,8,0,5,12,5,0 if troll else 8)
        box(leg,'boot',sign*3.6,2,-.5,5.7,4,7,6)
        box(leg,'wrap',sign*3.6,4,0,5.5,1.6,5.6,9)
        width=7 if troll or boar else 5
        box(arm,'sleeve',sign*9.5,19,0,width,12,6,0 if troll or boar else 2)
        box(arm,'cuff',sign*9.5,15.6,0,width+.5,3,6.6,8 if civilian else 4)
        box(arm,'trim',sign*9.5,17,0,width+.8,.9,6.9,3)
        box(arm,'paw',sign*9.5,11 if troll else 12.4,0,width,8 if troll else 4,6.2,0)
        if not civilian:
            box(arm,'pauldron',sign*10,24,0,width+(2 if wolf else 1),4,8,4)
            box(arm,'rim',sign*10,22.4,0,width+(2.2 if wolf else 1.2),1,8.2,3)
        ear=sign*(6 if troll else 4.5)
        box('head','ear',ear,33 if troll else 35,0,6 if troll else 3,3,3,0)
        box('head','inner ear',ear,33 if troll else 35,-1.6,4 if troll else 1.7,1.9,.4,1)
        if wolf or boar or troll: box('head','point',ear+sign*(3 if troll else .6),35 if troll else 37,0,2,3,2,0)
        if boar:
            box('head','nostril',sign*1.3,29.5,-8.9,1,1.6,.4,6)
            box('head','tusk',sign*3.7,28,-7,2,1.6,3,7)
            box('head','tusk curve',sign*4.6,29.5,-7,1.4,3.5,1.5,7)
            box('head','tip',sign*4.9,31.8,-7,.8,1.4,1,7)
        if wolf: box('head','ruff',sign*5,29,0,2.5,6,7,1)
        if troll: box('head','fang',sign*2.6,28,-7.8,1,3,1,7)
        z=-6.2 if troll else -4.2
        box('head','eye',sign*2.85,31.6,z,1.8,1.25,.5,5)
        box('head','glint',sign*2.55,31.9,z-.3,.5,.5,.25,7)
        box('head','brow',sign*3,32.7,z,3,.8,.8,1 if civilian else 6)
        if 'berserker' in model or 'brute' in model:
            for i in range(2): box(arm,'spine',sign*(9+i*3),27,0,1.6,3+i,1.6,7)
    if 'berserker' in model: box('head','mane',0,36,1,3,5,8,2)
    if 'hunter' in model:
        box('body','quiver',-4,23,6,4,14,4,8)
        for i in range(3): box('body','fletching',-5+i,31+i,6,.7,5,1,7)
        for i in range(-3,4): box('weapon','bow',-9.5,12.4+i*3,-4+abs(i)*1.5,1,3.3,2,9)
        box('weapon','string',-9.5,12.4,1,.3,19,.3,7)
    elif not civilian:
        box('weapon','haft',-9.5,12.4,-7,1.4,1.4,22,9)
        if troll:
            box('weapon','maul',-9.5,12,-16,6,10,6,8)
            box('weapon','iron',-9.5,12,-17,6.4,10.4,2,4)
        elif boar or wolf:
            box('weapon','blade',-9.5,12,-17,1.5,4,12,10)
            box('weapon','edge',-9.5,10,-17,1,1,13,11)
            box('weapon','guard',-9.5,12,-10,2,7,1.5,3)
        else:
            for e in guard['elements']:
                if e['name'].startswith('axe_'):
                    box('weapon',e['name'],*[(a+b)/2 for a,b in zip(e['from'],e['to'])],
                        *[round(b-a,3) for a,b in zip(e['from'],e['to'])],10)
            box('left_arm','shield',11,14,-4,10,13,2,9)
            box('left_arm','boss',11,14,-5.5,4,4,2,3)

def corvid():
    torso()
    elder=model=='raven_elder'
    box('body','robe',0,17,0,11,17,7,2)
    box('body','skirt',0,7,1,13,10,10,2)
    box('body','braid',0,3,1,13.4,1,10.4,3)
    box('body','gorget',0,25,-1,12,4,8,1)
    box('body','hunched neck',0,28,-2,8,6,7,0)
    box('head','crown',0,31,-4,9,8,9,0)
    box('head','upper bill',0,30,-10,5,3,5,9 if elder else 4)
    box('head','hook',0,29,-13,3.5,3,2,6)
    box('head','point',0,27.5,-13.6,2.5,1.5,1.4,6)
    box('head','mandible',0,28.3,-10,4,1,4,6)
    box('head','crest',0,35,-2,6,1.8,9,1)
    box('body','pendant',0,22,-5,2,3,1,5)
    for sign,side in [(-1,'right'),(1,'left')]:
        arm=side+'_arm'
        box('head','iris',sign*3,32,-8.55,1.8,1.5,.6,5)
        box('head','pupil',sign*2.7,32,-8.9,.65,1,.2,6)
        box('head','brow',sign*3,33,-8.5,3,.7,1,7 if elder else 1)
        box('head','plume',sign*4,34,0,2,2,9,1)
        box('body','stole',sign*3,13,-4.5,1.5,19,1,3)
        box('body','pin',sign*3,19,-5.2,1.8,2,.65,5)
        box(side+'_leg','talon',sign*3,1,-1,3.5,2,7,9)
        box(arm,'pinion',sign*8,21,0,5,11,5,0)
        box(arm,'band',sign*8.8,16,0,4.7,2,5,3)
        box(arm,'claw',sign*9.5,13,0,3.5,4,4,0)
        for i in range(5):
            box(arm,'primary',sign*(9+i*1.35),18+i*.55,2+i*1.6,2,14-i,3,i%2)
            box(arm,'coverts',sign*(10+i*1.35),21+i*.55,1+i*1.6,2,7-i*.6,3,1 if i!=3 else 3)
            box('body','tail fan',sign*(1+i),9+i,6+i*1.15,2,8,3,i%2)
        for i in range(3):
            box('body','hackle',sign*(2+i*1.4),24-i*.6,-5,1.6,4+i,1,7 if elder else 0)
    if elder:
        box('head','diadem',0,34,-4,9.3,1,9.5,3)
        box('head','stone',0,34,-9,2,2,1,5)
    else:
        for i in (-3,0,3):
            box('head','quill',i,36,0,1.5,6-abs(i),2,3)
    box('weapon','staff',-9.5,16,0,1.4,32,1.4,9)
    box('weapon','socket',-9.5,32,0,4,2,4,3)
    box('weapon','focus',-9.5,35,0,3,4,3,5)
    for i in (-1,1): box('weapon','fork',-9.5+i*2,34,0,1,5,1,3)

def tree():
    old=model.startswith('ancient')
    joint('body',(0,14,0),None)
    box('body','heartwood',0,19,0,11,20,10,0)
    box('body','crook',-1,30,1,10,10,9,0)
    for i in range(-3,4):
        box('body','furrow',i*1.9,19+i%3,-5,1.7,16+(i*i)%5,2,1 if i%2 else 8)
    for s,side in [(-1,'right'),(1,'left')]:
        leg,arm=side+'_leg',side+'_arm'
        joint(leg,(s*4,14,0))
        joint(arm,(s*5,24,0))
        box(leg,'buttress',s*4,10,0,6,10,7,0)
        box(leg,'root',s*5,5,0,5,6,6,1)
        for i in range(4):
            box(leg,'spur',s*(3+2*i),2,2-i*2,2.4,4,6,0)
            box(leg,'taper',s*(4+2*i),1,2-i*3,1.6,2,7,1)
        for i in range(4):
            box(arm,'fork',s*(7+2*i),25-i*i*.85+s,0,5,6,5,0 if i!=1 else 1)
        box(arm,'wrist',s*14,13+s,-1,4,9,5,1)
        for i in range(3):
            box(arm,'twig',s*(12+2*i),8+s+i,-3,1.6,8,2,0)
            box(arm,'talon',s*(12+2*i),5+s+i,-5,1.5,2,4,1)
        box('body','knot',s*3,25,-6,4,3,2,8)
        box('body','sap',s*3,25,-7,2.4,1.1,.6,5)
        box('body','brow',s*4,26.5,-7,4,1.5,1,1)
        for i in range(4):
            box('body','beard',s*(1+i*1.4),19+i,-6,1.6,12-i,2,2 if i%2 else 1)
    # Bent leader, broken limb and high crown. Each tuft overlaps its branch.
    for x,y,z,w,h in [(-5,33,1,6,9),(-9,36,2,5,6),(-12,39,2,4,8),
                      (-2,38,1,4,10),(2,42,1,6,4),(5,44,2,3,7),
                      (5,32,0,6,5),(9,34,-1,4,7),(12,36,-2,6,3),(15,38,-2,2,6)]:
        box('body','crotch',x,y,z,w,h,4,0)
    for x,y,z,w in [(-13,43,2,10),(-9,45,3,8),(6,48,1,10),(2,46,-2,8),(16,40,-2,8)]:
        box('body','needles',x,y,z,w,4,w-1,2)
        box('body','new growth',x-1,y+3,z,w-4,3,w-3,3)
        if old:box('body','trailing moss',x+2,y-4,z-2,2,8,2,2)
    if old:
        for s in (-1,1):
            box('body','bark plate',s*6,19,0,4,19,9,8)
            box('body','ancient root',s*6,13,-3,5,8,8,0)
        box('left_arm','lichen',10,27,0,9,4,8,2)
        box('right_arm','snag',-14,25,0,2,11,2,1)
        box('right_arm','sprouts',-15,31,0,8,4,7,3)
        box('body','spire',-3,47,2,4,10,5,1)
        box('body','high leaves',-4,53,2,10,6,8,2)
        box('body','top',-6,57,2,6,3,5,3)

def spider():
    joint('body',(0,8,0),None)
    box('body','abdomen',0,10,6,13,11,14,0)
    box('body','thorax',0,8,-3,10,8,10,1)
    box('body','mask',0,8,-8,9,6,3,6)
    for i in range(3):box('body','chevron',0,15.6,3+i*4,10-i*3,.6,2,2)
    for s in [-1,1]:
        box('body','fang',s*2,5,-10,2,5,2,7)
        for i in range(3):box('body','eye',s*(1+i*1.4),9-i*.6,-9.8,1,1.4,1,5)
        for i in range(4):
            leg='leg_'+str(i+(4 if s>0 else 0))
            z=-6+i*3
            joint(leg,(s*4,8,z))
            for k in range(4):
                box(leg,'arch',s*(5+2*k),9+k*1.5,z+(i-1.5)*k,2.6,3,3,2 if k==3 else 1)
            for k in range(5):
                box(leg,'shin',s*(13+k),13-k*2.5,z+(i-1.5)*(3+k*.5),2,3,2.5,3 if k==1 else 0)

def clip(action,ticks,tracks):
    name='animation.folk.'+action
    looping=action!='attack'
    a=dict(name=name,uuid=uid(action),length=ticks/20,loop='loop' if looping else 'once',snapping=20,animators={})
    runtime=dict(loop=looping,animation_length=ticks/20,bones={})
    for bone,frames in tracks.items():
        keys=[]
        track={}
        for tick,rotation in frames:
            keys.append(dict(channel='rotation',time=tick/20,uuid=uid(action+bone+str(tick)),
                        interpolation='linear',data_points=[dict(zip('xyz',map(str,(-rotation[0],-rotation[1],rotation[2]))))]))
            track[str(tick/20)]={'vector':rotation}
        a['animators'][uid(bone)]=dict(name=bone,type='bone',keyframes=keys)
        runtime['bones'][bone]={'rotation':track}
    project['animations'].append(a)
    animations[name]=runtime

def animate():
    web='spider' in model
    ent='treant' in model
    def sway(a,b,t):
        return [(0,a),(t//2,b),(t,a)]
    idle={'body':sway([0,0,0],[-2,0,1],60)}
    if 'head' in bones: idle['head']=sway([0,-6,0],[3,6,0],60)
    if 'tail' in bones: idle['tail']=sway([0,-14,0],[0,14,0],60)
    clip('idle',60,idle)
    for action,t in [('walk',(42 if model=='ancient_treant' else 32) if ent else 18),('run',22 if ent else 12)]:
        motion={'body':sway([0,0,-3],[0,0,3],t)}
        if web:
            for i in range(8):
                s=1 if i%2==(i//4) else -1
                motion['leg_'+str(i)]=[(0,[0,s*18,0]),(t/4,[0,0,10*s]),(t/2,[0,-s*18,0]),(3*t/4,[0,0,-10*s]),(t,[0,s*18,0])]
        else:
            for s,side in [(1,'left'),(-1,'right')]:
                angle=s*(28 if action=='walk' else 42)
                motion[side+'_leg']=sway([angle,0,0],[-angle,0,0],t)
                motion[side+'_arm']=sway([-angle*.4,0,0],[angle*.4,0,0],t)
        clip(action,t,motion)
    if any(i in model for i in ('civilian','merchant','elder')):return
    hit=impact(model)
    def swing(a,b):
        return [(0,[0,0,0]),(hit-3,a),(hit,b),(hit+2,b),(hit+9,[0,0,0])]
    attack={'body':swing([-12,-10,0],[14,6,0])}
    if web:
        for i in [0,4]: attack['leg_'+str(i)]=swing([-32,0,0],[15,0,0])
    elif 'hunter' in model:
        attack['right_arm']=swing([-84,-15,0],[-90,-12,0])
        attack['left_arm']=swing([-70,47,0],[-35,20,0])
        attack['weapon']=swing([84,0,0],[90,0,0])
    elif 'raven' in model:
        attack['right_arm']=swing([-62,0,-18],[-80,0,0])
        attack['weapon']=swing([62,0,0],[42,0,0])
        attack['left_arm']=swing([-85,0,45],[-78,0,0])
    else:
        attack['right_arm']=swing([-112,0,-16],[-48 if ent else 7,0,0])
        if ent or 'grendel' in model:attack['left_arm']=swing([-110,0,16],[-50,0,0])
    clip('attack',hit+9,attack)

def impact(name):
    return 7 if 'spider' in name or 'berserker' in name else 18 if 'treant' in name or 'grendel' in name else 15 if 'hunter' in name or 'raven' in name else 12

def write(path,obj):
    path.write_text(json.dumps(obj,separators=(',',':'))+'\n')

if __name__=='__main__':
    src.mkdir(exist_ok=True)
    for model,palette in styles.items():
        project=copy.deepcopy(guard)
        project.update(name=model,model_identifier=model,groups=[],elements=[],outliner=[],animations=[],geckolib_filepath_cache={})
        tex=png(palette)
        project['textures'][0].update(uuid=uid('texture'),name=model,source='data:image/png;base64,'+base64.b64encode(tex).decode())
        nodes,bones,animations={},{},{}
        if 'spider' in model: spider()
        elif 'treant' in model: tree()
        elif 'raven' in model: corvid()
        else: folk()
        animate()
        write(src/(model+'.bbmodel'),project)
        (assets/'textures/entity'/(model+'.png')).write_bytes(tex)
        if model!='cave_spider':
            desc=dict(identifier='geometry.'+model,texture_width=128,texture_height=128,visible_bounds_width=5,visible_bounds_height=6,visible_bounds_offset=[0,1.5,0])
            write(assets/'geo'/(model+'.geo.json'),{'format_version':'1.12.0','minecraft:geometry':[dict(description=desc,bones=list(bones.values()))]})
        write(assets/'animations'/(model+'.animation.json'),dict(format_version='1.8.0',animations=animations))
