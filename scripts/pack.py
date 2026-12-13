"""Fetch only the locked Forge pack into a private build repository."""
from pathlib import Path
import hashlib, subprocess, shutil, sys

for line in Path('pack/lock.txt').read_text().splitlines():
    digest, url = line.split()
    name = url.split('/')[-1]
    version = url.split('/')[-2]
    artifact = url.split('/')[-3]
    dest = Path('build/rpg-repo/local/rpg',artifact,version,name)
    dest.parent.mkdir(exist_ok=True, parents=True)
    if not dest.exists():
        subprocess.run(['curl','-fsSL','--retry','3',url,'-o',str(dest)],check=True)
    if hashlib.sha256(dest.read_bytes()).hexdigest()!=digest:
        sys.exit('Untrusted download '+name)
    dest.with_suffix('.pom').write_text(f'<project><modelVersion>4.0.0</modelVersion><groupId>local.rpg</groupId><artifactId>{artifact}</artifactId><version>{version}</version></project>')
    if 'server' in sys.argv:
        shutil.copy2(dest,'build/rpg-server/mods')
