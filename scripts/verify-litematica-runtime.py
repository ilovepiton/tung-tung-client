"""Exercise the original Litematica API in disposable offline Minecraft, without account data."""
from pathlib import Path
import json,subprocess,os,time,urllib.request,urllib.error,shutil
root=Path(__file__).resolve().parents[1];work=root/'build/litematica-qa-1.38.0';out=root/'artifacts/litematica-1.38.0';mc=Path.home()/'Library/Application Support/minecraft'
for p in [work/'mods',work/'config',out]:p.mkdir(parents=True,exist_ok=True)
for src in [root/'build/libs/tung-tung-bridge-1.38.0.jar',root/'.tools/fabric-api-0.162.0+26.3.jar',*list((root/'.tools/litematica').glob('*.jar'))]:shutil.copy2(src,work/'mods'/src.name)
(work/'options.txt').write_text('resourcePacks:[]\nenableVsync:false\nmaxFps:30\nrenderDistance:2\nsimulationDistance:5\nfullscreen:false\n')
java=mc/'runtime/java-runtime-epsilon/mac-os-arm64/java-runtime-epsilon/jre.bundle/Contents/Home/bin/java';cp=(root/'.tools/release-1.10.0/classpath.txt').read_text().strip();natives=root/'.tools/combat-1.13/natives';meta=json.loads((root/'.tools/minecraft-26.3.json').read_text())
args=[str(java),'-XstartOnFirstThread','-Xmx1200M','--enable-native-access=ALL-UNNAMED',f'-Djava.library.path={natives}',f'-Dorg.lwjgl.system.SharedLibraryExtractPath={natives}','-cp',cp,'net.fabricmc.loader.impl.launch.knot.KnotClient','--username','LitematicaQA','--uuid','11223344556677889900112233445566','--accessToken','0','--userType','msa','--version','26.3','--versionType','release','--gameDir',str(work),'--assetsDir',str(mc/'assets'),'--assetIndex',meta['assetIndex']['id'],'--width','960','--height','640']
with (out/'runtime.log').open('w') as log:
 child=subprocess.Popen(args,cwd=work,stdout=log,stderr=subprocess.STDOUT)
 try:
  def call(data=None):
   d=json.loads((work/'config/tun-tun-connection.json').read_text());req=urllib.request.Request('http://127.0.0.1:'+str(d['port'])+('/action' if data else '/state'),data=json.dumps(data).encode() if data else None,headers={'X-Tun-Token':d['token'],'Content-Type':'application/json'});return json.load(urllib.request.urlopen(req,timeout=5))
  deadline=time.monotonic()+120;s={}
  while time.monotonic()<deadline:
   assert child.poll() is None,'Game exited before integration checks'
   try:
    s=call()
    if s.get('litematica',{}).get('ready'):break
   except (OSError,ValueError):pass
   time.sleep(1)
  live=s.get('litematica',{});assert live.get('ready'),live
  assert live['litematicaVersion']=='0.29.1' and live['malilibVersion']=='0.30.2',live
  def setting(field,**values):return call({'action':'litematica','op':'setting','field':field,**values})['litematica']
  assert setting('ENABLE_RENDERING',enabled=False)['rendering'] is False
  assert setting('ENABLE_RENDERING',enabled=True)['rendering'] is True
  assert setting('ENABLE_SCHEMATIC_RENDERING',enabled=False)['schematic'] is False
  assert setting('ENABLE_SCHEMATIC_RENDERING',enabled=True)['schematic'] is True
  assert setting('ENABLE_PLACEMENT_BOXES_RENDERING',enabled=False)['boxes'] is False
  assert setting('ENABLE_PLACEMENT_BOXES_RENDERING',enabled=True)['boxes'] is True
  assert abs(setting('GHOST_BLOCK_ALPHA',value=.35)['opacity']-.35)<.001
  invalid=[]
  for field,values in [('GHOST_BLOCK_ALPHA',{'value':3}),('ARBITRARY_FIELD',{'enabled':True})]:
   try:setting(field,**values)
   except urllib.error.HTTPError as ex:assert ex.code==400;invalid.append(field)
  screens={}
  for op,expected in [('menu','GuiMainMenu'),('placements','GuiSchematicPlacementsList'),('load','GuiSchematicLoad')]:
   response=call({'action':'litematica','op':op});screens[op]=response.get('gameScreenType');assert screens[op]==expected,screens
  assert (work/'config/litematica.json').is_file()
  report={'passed':True,'minecraft':'26.3','litematica':live['litematicaVersion'],'malilib':live['malilibVersion'],'realScreens':screens,'renderSwitches':True,'opacity':.35,'invalidSettingsRejected':invalid,'configSaved':True,'accountFilesRead':False,'userProfileTouched':False}
  (out/'runtime-checks.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report),flush=True)
 finally:
  child.terminate()
  try:child.wait(timeout=20)
  except subprocess.TimeoutExpired:print('Disposable QA game did not close in 20 seconds; retained for inspection.',flush=True)
