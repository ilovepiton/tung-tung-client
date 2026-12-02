package dev.amethyst.finder;
import dev.amethyst.finder.core.CaveGeometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import java.util.*;

/** Incremental cave-volume scans. No light-source detection or block-light threshold. */
public final class LightFinder {
 private final FinderConfig config;private ClientLevel world;private int settingsHash,ticks,revision,selectedRevision=-1,selectedBucket=-1;private Job current;
 private final Map<Long,List<CaveGeometry.Box>> cache=new LinkedHashMap<>();private final Map<Long,Integer> scanned=new HashMap<>();private final ArrayDeque<LevelChunk> queue=new ArrayDeque<>();private List<CaveGeometry.Box> nearby=List.of();private int total;
 public LightFinder(FinderConfig c){config=c;}
 private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
 public void invalidate(LevelChunk c){long k=key(c.getPos().x(),c.getPos().z());revision++;cache.remove(k);scanned.remove(k);if(current!=null&&current.chunk==c)current.dirty=true;}
 private boolean loaded(CaveGeometry.Box b){return world.getChunkSource().getChunk(b.minX()>>4,b.minZ()>>4,ChunkStatus.FULL,false)!=null;}
 private boolean cavity(BlockState s){return s.isAir()||config.caveHighlightFluids&&(s.is(Blocks.WATER)||s.is(Blocks.LAVA)||s.is(Blocks.BUBBLE_COLUMN));}
 public void tick(Minecraft client){
  int hash=Objects.hash(config.isModuleEnabled("light_finder"),config.lightFinderRange,config.lightFinderMaxY,config.caveHighlightMinY,config.caveHighlightFluids);
  if(world!=client.level||hash!=settingsHash){world=client.level;settingsHash=hash;cache.clear();scanned.clear();queue.clear();current=null;ticks=0;revision++;nearby=List.of();selectedBucket=-1;total=0;}
  if(world==null||client.player==null||!config.isModuleEnabled("light_finder"))return;
  if(ticks++%20==0){
   int cx=client.player.chunkPosition().x(),cz=client.player.chunkPosition().z(),radius=(config.lightFinderRange+15)/16;var chunks=new ArrayList<LevelChunk>();
   for(int x=cx-radius;x<=cx+radius;x++)for(int z=cz-radius;z<=cz+radius;z++){
    if((x-cx)*(x-cx)+(z-cz)*(z-cz)>(radius+1)*(radius+1))continue;
    var c=world.getChunkSource().getChunk(x,z,ChunkStatus.FULL,false);if(c!=null)chunks.add(c);
   }
   chunks.sort(Comparator.comparingInt(c->{int dx=c.getPos().x()-cx,dz=c.getPos().z()-cz;return dx*dx+dz*dz;}));
   if(chunks.size()>1024)chunks.subList(1024,chunks.size()).clear();var alive=new HashSet<Long>();queue.clear();
   for(var c:chunks){long k=key(c.getPos().x(),c.getPos().z());alive.add(k);if(ticks-scanned.getOrDefault(k,-1000)>200&&(current==null||current.chunk!=c))queue.add(c);}
   if(cache.keySet().retainAll(alive))revision++;scanned.keySet().retainAll(alive);
  }
  long deadline=System.nanoTime()+1_000_000L;
  while(System.nanoTime()<deadline){
   if(current==null){var c=queue.poll();if(c==null)break;current=new Job(c);}
   if(world.getChunkSource().getChunk(current.chunk.getPos().x(),current.chunk.getPos().z(),ChunkStatus.FULL,false)!=current.chunk){cache.remove(current.key);scanned.remove(current.key);revision++;current=null;continue;}
   if(current.step(deadline)){if(!current.dirty){cache.put(current.key,CaveGeometry.merge(current.runs).stream().map(b->b.offset(current.chunk.getPos().getMinBlockX(),current.chunk.getPos().getMinBlockZ())).toList());scanned.put(current.key,ticks);revision++;}current=null;}
  }
 }
 private final class Job{
  final LevelChunk chunk;final long key;final List<CaveGeometry.Run> runs=new ArrayList<>();final BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();int column,y,runHigh=Integer.MIN_VALUE;boolean dirty,initialized,roof;
  Job(LevelChunk c){chunk=c;key=key(c.getPos().x(),c.getPos().z());}
  boolean step(long deadline){
   int bottom=Math.max(world.getMinY(),config.caveHighlightMinY),ops=0;
   while(column<256){
    int x=column&15,z=column>>4;
    if(!initialized){y=world.getMaxY();roof=false;initialized=true;}
    while(y>=bottom){
     if((++ops&63)==0&&System.nanoTime()>=deadline)return false;
     pos.set(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z);var state=chunk.getBlockState(pos);
     if(!roof){if(state.canOcclude()&&!state.is(net.minecraft.tags.BlockTags.LEAVES))roof=true;y--;continue;}
     if(y>config.lightFinderMaxY){y--;continue;}
     boolean air=cavity(state);
     if(air&&runHigh==Integer.MIN_VALUE)runHigh=y+1;
     if(!air&&runHigh!=Integer.MIN_VALUE){runs.add(new CaveGeometry.Run(x,z,y+1,runHigh));runHigh=Integer.MIN_VALUE;}
     y--;
    }
    if(runHigh!=Integer.MIN_VALUE){runs.add(new CaveGeometry.Run(x,z,bottom,runHigh));runHigh=Integer.MIN_VALUE;}
    column++;initialized=false;
   }return true;
  }
 }
 private static double distance(CaveGeometry.Box b,double x,double y,double z){double dx=Math.max(b.minX()-x,Math.max(0,x-b.maxX())),dy=Math.max(b.minY()-y,Math.max(0,y-b.maxY())),dz=Math.max(b.minZ()-z,Math.max(0,z-b.maxZ()));return dx*dx+dy*dy+dz*dz;}
 public List<CaveGeometry.Box> cavities(Minecraft client){
  if(world==null||client.level!=world||client.player==null||!config.isModuleEnabled("light_finder"))return List.of();double range=(double)config.lightFinderRange*config.lightFinderRange;
  if(selectedBucket!=ticks/5||selectedRevision!=revision){selectedBucket=ticks/5;selectedRevision=revision;var found=cache.values().stream().flatMap(Collection::stream).filter(b->distance(b,client.player.getX(),(b.minY()+b.maxY())*.5,client.player.getZ())<=range&&loaded(b)).sorted(Comparator.comparingDouble(b->distance(b,client.player.getX(),client.player.getY(),client.player.getZ()))).toList();total=found.size();nearby=found.stream().limit(2048).toList();}
  return nearby;
 }
 public String status(Minecraft client){return !config.isModuleEnabled("light_finder")?"Off":cache.size()+" chunks checked · "+cavities(client).size()+" cave shapes shown · "+(queue.size()+(current==null?0:1))+" pending";}
 public Map<String,Object> state(Minecraft client){var boxes=cavities(client);return Map.of("mode","caves","status",status(client),"checked",cache.size(),"pending",queue.size()+(current==null?0:1),"count",boxes.size(),"total",total,"limited",total>boxes.size(),"marks",boxes.stream().limit(8).map(b->Map.of("x",b.minX(),"y",b.minY(),"z",b.minZ(),"width",b.maxX()-b.minX(),"height",b.maxY()-b.minY(),"length",b.maxZ()-b.minZ())).toList());}
}
