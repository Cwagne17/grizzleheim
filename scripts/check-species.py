"""Validate the source, export, timings, content and FTB campaign cross-references."""
import base64, json, re, struct
from pathlib import Path
from species import src, assets, styles, impact
data=Path('src/main/resources/data/grizzleheim')
lang=json.loads((assets/'lang/en_us.json').read_text())
for name in styles:
    source=json.loads((src/(name+'.bbmodel')).read_text())
    model='forest_spider' if name=='cave_spider' else name
    geometry=json.loads((assets/'geo'/(model+'.geo.json')).read_text())['minecraft:geometry'][0]
    clips=json.loads((assets/'animations'/(name+'.animation.json')).read_text())['animations']
    tex=(assets/'textures/entity'/(name+'.png')).read_bytes()
    assert struct.unpack('>II',tex[16:24])==(128,128)
    assert tex==base64.b64decode(source['textures'][0]['source'].split(',')[1])
    names={b['name'] for b in geometry['bones']}
    assert names=={g['name'] for g in source['groups']}
    assert sum(len(b['cubes']) for b in geometry['bones'])==len(source['elements'])
    for b in geometry['bones']:
        assert 'parent' not in b or b['parent'] in names
        for c in b['cubes']:
            assert len(c['uv'])==6 and min(c['size'])>0
            for face in c['uv'].values():
                for n,size in zip(face['uv'],face['uv_size']):
                    assert 0<=n<=128 and 0<=n+size<=128
    assert set(clips)=={a['name'] for a in source['animations']}
    for a in source['animations']:
        clip=clips[a['name']]
        assert set(clip['bones'])<=names and a['length']==clip['animation_length']
        for track in a['animators'].values():
            for k in track['keyframes']:
                p=k['data_points'][0]
                assert clip['bones'][track['name']]['rotation'][str(k['time'])]['vector']==[-float(p['x']),-float(p['y']),float(p['z'])]
    if 'animation.folk.attack' in clips:
        assert str(impact(name)/20) in clips['animation.folk.attack']['bones']['body']['rotation']
    assert lang['entity.grizzleheim.'+name]
    json.loads((data/'loot_tables/entities'/(name+'.json')).read_text())
def read_chapter(path):
    return json.loads(re.sub(r'(\d)d([,\n])',r'\1\2',path.read_text()))

seen=set()
chapters=sorted(map(read_chapter,Path('pack/quests/chapters').glob('*.snbt')),key=lambda c:c.get('order_index',0))
assert len(chapters)==7
for chapter in chapters:
    if chapter.get('order_index',0):
        region=chapter['filename']
        json.loads((data/'loot_tables/champions'/(region+'.json')).read_text())
        for suffix in ('mark','seal','trophy'):
            name=region+'_'+suffix
            assert lang['item.grizzleheim.'+name]
            json.loads((assets/'models/item'/(name+'.json')).read_text())
    for q in chapter['quests']:
        assert q['id'] not in seen and set(q.get('dependencies',[]))<=seen
        seen.add(q['id'])
        for task in q['tasks']:
            key=task['advancement'].split(':')[1]
            assert 'witness' in json.loads((data/'advancements'/(key+'.json')).read_text())['criteria']
print(f'Checked {len(styles)} projects and {len(seen)} campaign nodes')
