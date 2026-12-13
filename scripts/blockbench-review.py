"""Round trip our local projects in fresh Blockbench desktop tabs using MCP 1.10.1."""
import base64
import json
from pathlib import Path
import sys
import time
import urllib.request

session = ''
output = Path('build/review')
output.mkdir(exist_ok=True, parents=True)

def request(method, **params):
    global session
    body = json.dumps(dict(jsonrpc='2.0', id=1, method=method, params=params)).encode()
    headers = {'Content-Type':'application/json', 'Accept':'application/json, text/event-stream'}
    if session:
        headers['mcp-session-id'] = session
    req = urllib.request.Request('http://localhost:3000/bb-mcp', body, headers)
    with urllib.request.urlopen(req, timeout=30) as response:
        session = response.headers.get('mcp-session-id',session)
        return json.load(response)['result']

def tool(name, **args):
    result = request('tools/call', name=name, arguments=args)
    if result.get('isError'):
        raise RuntimeError(result['content'][0]['text'])
    return result['content'][0]

def evaluate(code):
    text = tool('risky_eval', code=code)['text']
    if text.startswith('Error'):
        raise ValueError(text)
    return text

request('initialize',protocolVersion='2025-03-26',capabilities={},clientInfo=dict(name='studio',version='1'))
angles = dict(front=[0,20,-85],side=[-85,20,0],rear=[0,20,85],angle=[-55,45,-75],strike=[-70,38,-58])
for path in sorted(Path('art/blockbench/families').glob('*.bbmodel')):
    if sys.argv[1:] and path.stem not in sys.argv[1:]:
        continue
    model = json.loads(path.read_text())
    # Encode all texture data as JSON with escaped slashes for the MCP comment filter.
    data = json.dumps(model,allow_nan=False).replace('/',r'\u002f')
    stats = evaluate("(()=>{newProject(Formats.geckolib_model);Codecs.project.parse("+data+
                     ",'');return [Project.name,Cube.all.length,Animation.all.length,Texture.all.length]})()")
    if json.loads(stats)!=[path.stem,len(model['elements']),len(model['animations']),1]:
        raise ValueError(stats)
    time.sleep(.25)
    report = json.loads(tool('geckolib_validate_model')['text'])
    if not report['valid']:
        raise ValueError(report)
    print(path.stem,stats,report['warnings'],'warnings')
    for angle,camera in angles.items():
        if angle=='strike':
            evaluate("""(()=>{Modes.options.animate.select();let a=Animation.all.at(-1);a.select();
                Timeline.setTime(a.name.endsWith('attack')?a.length-0.55:0.2);Animator.preview();return a.name})()""")
        image = tool('set_camera_angle',position=camera,target=[0,28 if 'treant' in path.stem else 20,0],projection='perspective',fov=56 if 'treant' in path.stem else 48,max_size=460)
        if 'data' not in image:
            image = tool('capture_screenshot',max_size=460)
        (output/f'{path.stem}-{angle}.png').write_bytes(base64.b64decode(image['data']))
    tool('set_mode',mode_id='edit')
