"""Disposable offline Minecraft integration test. No account data; no real server login."""
from pathlib import Path
import json,subprocess,os,time,urllib.request,shutil
root=Path(__file__).resolve().parents[1];work=root/'build/protocol-qa-1.36.7';out=root/'artifacts/protocol-1.36.7';mc=Path.home()/'Library/Application Support/minecraft'
for p in [work/'mods',work/'config',out]:p.mkdir(parents=True,exist_ok=True)
for src in [root/'build/libs/tung-tung-bridge-1.36.7.jar',root/'.tools/fabric-api-0.162.0+26.3.jar',root/'.tools/viafabricplus-5.1.3/ViaFabricPlus-5.1.3.jar']:shutil.copy2(src,work/'mods'/src.name)
(work/'options.txt').write_text('resourcePacks:[]\nenableVsync:true\nmaxFps:30\nrenderDistance:2\nsimulationDistance:5\nfullscreen:false\n')
java=mc/'runtime/java-runtime-epsilon/mac-os-arm64/java-runtime-epsilon/jre.bundle/Contents/Home/bin/java';cp=(root/'.tools/release-1.10.0/classpath.txt').read_text().strip();natives=root/'.tools/combat-1.13/natives';meta=json.loads((root/'.tools/minecraft-26.3.json').read_text())
args=[str(java),'-XstartOnFirstThread','-Xmx1200M','--enable-native-access=ALL-UNNAMED',f'-Djava.library.path={natives}',f'-Dorg.lwjgl.system.SharedLibraryExtractPath={natives}','-cp',cp,'net.fabricmc.loader.impl.launch.knot.KnotClient','--username','ProtocolQA','--uuid','11223344556677889900112233445566','--accessToken','0','--userType','msa','--version','26.3','--versionType','release','--gameDir',str(work),'--assetsDir',str(mc/'assets'),'--assetIndex',meta['assetIndex']['id'],'--width','960','--height','640']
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
    if s.get('protocolCompatibility',{}).get('ready'):break
   except (OSError,ValueError):pass
   time.sleep(1)
  assert s.get('protocolCompatibility',{}).get('protocolId')==-2,s.get('protocolCompatibility')
  chosen=call({'action':'server_protocol','version':'1.21.11'});assert chosen['protocolCompatibility']['protocolId']==774,chosen['protocolCompatibility']
  assert chosen['protocolCompatibility']['configured']=='1.21.11'
  auto=call({'action':'server_protocol','version':'auto'});assert auto['protocolCompatibility']['protocolId']==-2
  rejected=False
  try:call({'action':'server_protocol','version':'invalid'})
  except urllib.error.HTTPError as ex:rejected=ex.code==400
  assert rejected
  report={'passed':True,'realMinecraft':'26.3','realViaFabricPlus':'5.1.3','startupAutoProtocolId':-2,'explicit12111ProtocolId':774,'autoRestored':True,'invalidSelectionRejected':True,'screen':s.get('gameScreenType'),'serverLoginTested':False,'accountFilesRead':False}
  (out/'runtime-checks.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report),flush=True)
 finally:
  child.terminate()
  try:child.wait(timeout=20)
  except subprocess.TimeoutExpired:print('QA process did not close within 20 seconds; retained for inspection.',flush=True)
