"""Bounded real Minecraft test, isolated from the user's account, world and mods."""
from pathlib import Path
import subprocess,os,json,shutil,zipfile
r=Path(__file__).resolve().parents[1];work=r/'build/light-finder-qa-1.39.0';game=work/'game';out=r/'artifacts/light-finder-1.39.0/engine';classes=work/'classes'
for p in [game/'mods',classes,out]:p.mkdir(parents=True,exist_ok=True)
if (game/'saves/LightQA').exists():shutil.rmtree(game/'saves/LightQA')
(out/'report.json').unlink(missing_ok=True)
java=Path.home()/'Library/Application Support/minecraft/runtime/java-runtime-epsilon/mac-os-arm64/java-runtime-epsilon/jre.bundle/Contents/Home/bin';cp=(r/'.tools/release-1.10.0/classpath.txt').read_text().strip().split(os.pathsep);core=r/'build/libs/tung-tung-bridge-1.39.0.jar';compilecp=cp+[str(core)]+list(map(str,(r/'.tools/release-1.10.0/compile-fabric').glob('*.jar')))
subprocess.run([str(java/'javac'),'--release','25','-proc:none','-cp',os.pathsep.join(compilecp),'-d',str(classes),str(r/'src/qa/java/qa/LightFinderQa.java')],check=True)
with zipfile.ZipFile(game/'mods/light-finder-qa.jar','w',zipfile.ZIP_DEFLATED) as z:
 z.writestr('fabric.mod.json',json.dumps({'schemaVersion':1,'id':'light_finder_qa','version':'1','environment':'client','entrypoints':{'client':['qa.LightFinderQa']},'depends':{'amethyst_chunk_finder':'*'}}))
 for p in classes.rglob('*.class'):z.write(p,p.relative_to(classes))
for src in [core,r/'.tools/fabric-api-0.162.0+26.3.jar']:shutil.copy2(src,game/'mods'/src.name)
(game/'options.txt').write_text('resourcePacks:[]\nenableVsync:false\nmaxFps:40\nrenderDistance:2\nsimulationDistance:5\nfullscreen:false\n');natives=r/'.tools/combat-1.13/natives';meta=json.loads((r/'.tools/minecraft-26.3.json').read_text())
args=[str(java/'java'),'-XstartOnFirstThread','-Xmx800M','-XX:ActiveProcessorCount=2','-XX:TieredStopAtLevel=1',f'-Dtung.qa.output={out}','--enable-native-access=ALL-UNNAMED',f'-Djava.library.path={natives}',f'-Dorg.lwjgl.system.SharedLibraryExtractPath={natives}','-cp',os.pathsep.join(cp),'net.fabricmc.loader.impl.launch.knot.KnotClient','--username','LightQA','--uuid','11223344556677889900112233445566','--accessToken','0','--userType','msa','--version','26.3','--versionType','release','--gameDir',str(game),'--assetsDir',str(Path.home()/'Library/Application Support/minecraft/assets'),'--assetIndex',meta['assetIndex']['id'],'--width','960','--height','640']
with (out/'game.log').open('w') as log:
 child=subprocess.Popen(args,cwd=game,stdout=log,stderr=subprocess.STDOUT)
 try:child.wait(timeout=240)
 except subprocess.TimeoutExpired:child.terminate();child.wait(timeout=20);raise SystemExit('QA renderer/startup timed out after 240 seconds; no successful engine verification claimed.')
report=json.loads((out/'report.json').read_text());print(json.dumps(report,indent=2));assert report['passed']
