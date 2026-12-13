"""Create an ignored streaming resource pack using only local tracks."""
from pathlib import Path
import json

root=Path('run/rpg/resourcepacks/GrizzleheimLocal')
assets=root/'assets/grizzleheim'
folder=assets/'sounds/music'
folder.mkdir(parents=True,exist_ok=True)
(root/'pack.mcmeta').write_text(json.dumps({'pack':{'pack_format':15,'description':'Grizzleheim • private score'}}))
events={}
for name in json.loads(Path('src/main/resources/assets/grizzleheim/sounds.json').read_text()):
    key=name.split('.')[1]
    files=sorted(folder.glob(key+'.ogg'))+sorted(folder.glob(key+'_[0-9]*.ogg'))
    if files:
        events[name]={'replace':True,'sounds':[{'stream':True,'name':'grizzleheim:music/'+p.stem} for p in files]}
(assets/'sounds.json').write_text(json.dumps(events,indent=2))
print(folder,len(events),'custom playlists')
