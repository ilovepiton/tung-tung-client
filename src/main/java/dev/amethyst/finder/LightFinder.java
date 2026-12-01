package dev.amethyst.finder;
import dev.amethyst.finder.core.LightSourceType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import java.util.*;

/** Incremental received-chunk scans; light samples are explicitly distinct from known source blocks. */
public final class LightFinder {
 public record Mark(BlockPos pos,String label,int brightness,boolean hint){}
 public record Chunk(int x,int z){}
 private final FinderConfig config;private ClientLevel world;private int settingsHash,ticks,revision,selectedRevision=-1,selectedBucket=-1;private List<Mark> nearby=List.of();private Job current;
 private final Map<Long,List<Mark>> cache=new LinkedHashMap<>();private final Map<Long,Integer> scanned=new HashMap<>();private final ArrayDeque<LevelChunk> queue=new ArrayDeque<>();
 public LightFinder(FinderConfig c){config=c;}
 public static LightSourceType type(BlockState state){return state==null?null:LightSourceType.find(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());}
 private boolean selected(BlockState state){var t=type(state);return t!=null&&Boolean.TRUE.equals(config.lightFinderTargets.get(t.id()))&&state.getLightEmission()>=config.lightFinderMinLevel;}
 private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
 public void invalidate(LevelChunk c){revision++;scanned.remove(key(c.getPos().x(),c.getPos().z()));if(current!=null&&current.chunk==c)current.dirty=true;}
 private boolean loaded(BlockPos p){return world.getChunkSource().getChunk(p.getX()>>4,p.getZ()>>4,ChunkStatus.FULL,false)!=null;}
 private boolean underground(BlockPos p){return !config.lightFinderUnderground||world.getBrightness(LightLayer.SKY,p)==0&&!world.canSeeSky(p);}
 private boolean naturalNearby(BlockPos p){
  if(!config.lightFinderHideNatural)return false;
  for(var direction:net.minecraft.core.Direction.values())for(int n=1;n<=4;n++){
   BlockPos q=p.relative(direction,n);if(!loaded(q))continue;var s=world.getBlockState(q);String id=BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
   if(id.equals("lava")||id.equals("glowstone")||id.equals("shroomlight")||id.equals("glow_lichen")||id.equals("magma_block"))return true;
  }return false;
 }
 public void tick(Minecraft client){
  int hash=Objects.hash(config.isModuleEnabled("light_finder"),config.lightFinderMode,config.lightFinderRange,config.lightFinderMaxY,config.lightFinderMinLevel,config.lightFinderUnderground,config.lightFinderHideNatural,config.lightFinderTargets);
  if(world!=client.level||hash!=settingsHash){world=client.level;settingsHash=hash;cache.clear();scanned.clear();queue.clear();current=null;ticks=0;revision++;nearby=List.of();selectedBucket=-1;}
  if(world==null||client.player==null||!config.isModuleEnabled("light_finder"))return;
  if(ticks++%20==0){
   int cx=client.player.chunkPosition().x(),cz=client.player.chunkPosition().z(),radius=(config.lightFinderRange+15)/16;
   var chunks=new ArrayList<LevelChunk>();
   for(int x=cx-radius;x<=cx+radius;x++)for(int z=cz-radius;z<=cz+radius;z++){
    if((x-cx)*(x-cx)+(z-cz)*(z-cz)>(radius+1)*(radius+1))continue;
    var c=world.getChunkSource().getChunk(x,z,ChunkStatus.FULL,false);if(c!=null)chunks.add(c);
   }
   chunks.sort(Comparator.comparingInt(c->{int dx=c.getPos().x()-cx,dz=c.getPos().z()-cz;return dx*dx+dz*dz;}));
   if(chunks.size()>256)chunks.subList(256,chunks.size()).clear();var alive=new HashSet<Long>();queue.clear();
   for(var c:chunks){long k=key(c.getPos().x(),c.getPos().z());alive.add(k);if(ticks-scanned.getOrDefault(k,-1000)>100)queue.add(c);}
   cache.keySet().retainAll(alive);scanned.keySet().retainAll(alive);
  }
  long deadline=System.nanoTime()+1_000_000L;
  while(System.nanoTime()<deadline){
   if(current==null){var c=queue.poll();if(c==null)break;current=new Job(c);}
   if(world.getChunkSource().getChunk(current.chunk.getPos().x(),current.chunk.getPos().z(),ChunkStatus.FULL,false)!=current.chunk){cache.remove(current.key);scanned.remove(current.key);current=null;continue;}
   if(current.step(deadline)){cache.put(current.key,List.copyOf(current.marks));revision++;if(!current.dirty)scanned.put(current.key,ticks);current=null;}
  }
 }
 private final class Job{
  final LevelChunk chunk;final long key;final List<Mark> marks=new ArrayList<>();int section,index,sectionMarks;boolean dirty;
  Job(LevelChunk c){chunk=c;key=key(c.getPos().x(),c.getPos().z());}
  boolean step(long deadline){
   var sections=chunk.getSections();int ops=0;
   while(section<sections.length&&world.getMinY()+section*16<=config.lightFinderMaxY){
    var s=sections[section];boolean sources=config.lightFinderMode.equals("sources");
    if(index==0&&sources&&(s.hasOnlyAir()||!s.maybeHas(LightFinder.this::selected))){section++;continue;}
    while(index<4096){
     if((++ops&31)==0&&System.nanoTime()>=deadline)return false;
     int i=index++,x=i&15,z=(i>>4)&15,y=(i>>8)&15;int height=world.getMinY()+section*16+y;
     if(height>config.lightFinderMaxY||sectionMarks>=12||marks.size()>=512)continue;
     var state=s.getBlockState(x,y,z);boolean source=selected(state),hint=!sources&&!source&&state.isAir()&&(x&3)==0&&(y&3)==0&&(z&3)==0;
     if(source||hint){var pos=new BlockPos(chunk.getPos().getMinBlockX()+x,height,chunk.getPos().getMinBlockZ()+z);int light=source?state.getLightEmission():world.getBrightness(LightLayer.BLOCK,pos);
      if(light>=config.lightFinderMinLevel&&underground(pos)&&(!hint||!naturalNearby(pos))){marks.add(new Mark(pos,source?type(state).label:"Light signal",light,!source));sectionMarks++;}
     }
    }
    index=0;section++;sectionMarks=0;
   }return true;
  }
 }
 public List<Mark> marks(Minecraft client){
  if(world==null||client.level!=world||client.player==null||!config.isModuleEnabled("light_finder"))return List.of();double range=(double)config.lightFinderRange*config.lightFinderRange;
  if(selectedBucket!=ticks/5){selectedBucket=ticks/5;selectedRevision=revision;nearby=cache.values().stream().flatMap(Collection::stream).filter(m->{double dx=m.pos.getX()+.5-client.player.getX(),dz=m.pos.getZ()+.5-client.player.getZ();return dx*dx+dz*dz<=range;}).sorted(Comparator.comparingDouble(m->m.pos.distToCenterSqr(client.player.position()))).limit(config.lightFinderLimit*2L).toList();}
  return nearby.stream().filter(m->{double dx=m.pos.getX()+.5-client.player.getX(),dz=m.pos.getZ()+.5-client.player.getZ();return dx*dx+dz*dz<=range&&loaded(m.pos)&&underground(m.pos);}).filter(m->{var s=world.getBlockState(m.pos);return m.hint?s.isAir()&&world.getBrightness(LightLayer.BLOCK,m.pos)>=config.lightFinderMinLevel:selected(s);}).limit(config.lightFinderLimit).toList();
 }
 public List<Chunk> chunks(Minecraft client){return marks(client).stream().map(m->new Chunk(m.pos.getX()>>4,m.pos.getZ()>>4)).distinct().limit(32).toList();}
 public String status(Minecraft client){return !config.isModuleEnabled("light_finder")?"Off":cache.size()+" chunks checked · "+marks(client).size()+" light signals · "+(queue.size()+(current==null?0:1))+" pending";}
 public Map<String,Object> state(Minecraft client){var marks=marks(client);return Map.of("status",status(client),"checked",cache.size(),"pending",queue.size()+(current==null?0:1),"count",marks.size(),"marks",marks.stream().map(m->Map.of("x",m.pos.getX(),"y",m.pos.getY(),"z",m.pos.getZ(),"brightness",m.brightness,"label",m.label,"hint",m.hint)).toList());}
}
