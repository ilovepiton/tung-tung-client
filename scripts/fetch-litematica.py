"""Fetch the pinned original Fabric mods and matching LGPL source snapshots."""
from pathlib import Path
import hashlib,json,subprocess
root=Path(__file__).resolve().parents[1]
for mod in json.loads((root/'packaging/litematica-mods.json').read_text()):
 for url,target,algorithm,digest in [
  (mod['url'],root/'.tools/litematica'/mod['file'],'sha512',mod['sha512']),
  (mod['sourceArchive'],root/'.tools/litematica-source'/(mod['id']+'-source.zip'),'sha256',mod['sourceSha256'])
 ]:
  target.parent.mkdir(parents=True,exist_ok=True)
  if target.exists() and hashlib.new(algorithm,target.read_bytes()).hexdigest()==digest:continue
  pending=target.with_suffix('.download')
  try:
   subprocess.run(['curl','--fail','--location','--silent','--show-error','--proto','=https','--tlsv1.2',url,'--output',str(pending)],check=True)
   if hashlib.new(algorithm,pending.read_bytes()).hexdigest()!=digest:raise ValueError('Checksum mismatch: '+target.name)
   pending.replace(target)
  finally:pending.unlink(missing_ok=True)
 print('Verified '+mod['id']+': '+mod['file'])
