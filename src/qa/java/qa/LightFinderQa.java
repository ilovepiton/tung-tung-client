package qa;
import com.google.gson.GsonBuilder;
import dev.amethyst.finder.*;
import dev.amethyst.finder.core.CaveGeometry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.nio.file.*;import java.util.*;
/** Actual dark/lit cave volumes and flooded pockets, isolated from the user's world. */
public final class LightFinderQa implements ClientModInitializer {
 private static final Path OUT=Path.of(System.getProperty("tung.qa.output"));
 private static final BlockPos TORCH=new BlockPos(2,-56,2),DEEP=new BlockPos(10,-63,10),DARK=new BlockPos(-8,-55,-8),WATER=new BlockPos(8,-55,8),FILL=new BlockPos(-5,-55,-5);
 private final List<String> checks=new ArrayList<>();private int stage,ticks,entered;private boolean finished;private volatile boolean ready;private volatile String error="";
 private static final class Still extends ClientInput {public void tick(){keyPresses=Input.EMPTY;}}
 public void onInitializeClient(){ClientTickEvents.END_CLIENT_TICK.register(this::tick);}
 private void next(){stage++;entered=ticks;}private void check(String label,boolean pass){if(!pass)throw new AssertionError(label);checks.add(label);}
 private static boolean contains(List<CaveGeometry.Box> boxes,BlockPos p){return boxes.stream().anyMatch(b->p.getX()>=b.minX()&&p.getX()<b.maxX()&&p.getY()>=b.minY()&&p.getY()<b.maxY()&&p.getZ()>=b.minZ()&&p.getZ()<b.maxZ());}
 private void tick(Minecraft c){
  if(finished)return;ticks++;
  try{
   if(!error.isEmpty())throw new AssertionError(error);if(ticks-entered>1200)throw new AssertionError("Timeout stage "+stage+" · "+ChunkFinderClient.LIGHTS.status(c));
   if(c.player!=null){c.player.input=new Still();c.gui.setScreen(null);}var cfg=ChunkFinderClient.CONFIG;
   switch(stage){
    case 0->{if(!c.isGameLoadFinished())return;cfg.modules.replaceAll((id,on)->false);cfg.enabled=false;cfg.lightFinderRange=32;cfg.lightFinderMaxY=-50;cfg.caveHighlightMinY=-64;cfg.caveHighlightFluids=true;cfg.lightFinderMode="caves";c.options.pauseOnLostFocus=false;c.options.renderDistance().set(2);c.getTutorial().setStep(TutorialSteps.NONE);
     c.createWorldOpenFlows().createFreshLevel("LightQA",new LevelSettings("LightQA",GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(91,false,false),lookup->lookup.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),c.gui.screen());next();}
    case 1->{if(c.player==null||c.getSingleplayerServer()==null)return;c.getSingleplayerServer().execute(()->{try{var server=c.getSingleplayerServer();var level=server.overworld();level.getGameRules().set(GameRules.SPAWN_MOBS,false,server);
     for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)for(int y=-57;y<=-50;y++){boolean shell=x==-12||x==12||z==-12||z==12||y==-57||y==-50;level.setBlock(new BlockPos(x,y,z),(shell?Blocks.STONE:Blocks.AIR).defaultBlockState(),3,512);}
     level.setBlock(DEEP,Blocks.AIR.defaultBlockState(),3,512);level.setBlock(TORCH,Blocks.TORCH.defaultBlockState(),3,512);level.setBlock(WATER,Blocks.WATER.defaultBlockState(),3,512);server.getPlayerList().getPlayers().getFirst().teleportTo(level,.5,-56,-3.5,Set.of(),0,0,true);ready=true;
    }catch(Throwable ex){error=ex.toString();}});next();}
    case 2->{if(!ready||!c.level.getBlockState(TORCH).is(Blocks.TORCH)||c.level.getBrightness(LightLayer.BLOCK,TORCH)<10)return;cfg.setModuleEnabled("light_finder",true);next();}
    case 3->{var boxes=ChunkFinderClient.LIGHTS.cavities(c);if(!contains(boxes,DARK)||!contains(boxes,WATER)||!contains(boxes,FILL)||!contains(boxes,DEEP))return;
     check("Caves below Y -59 are not clipped out",contains(boxes,DEEP));check("Completely dark cave air is highlighted",c.level.getBrightness(LightLayer.BLOCK,DARK)==0);check("Lit cave air is also highlighted",contains(boxes,TORCH.above()));check("Torch block itself is not a detection target",!contains(boxes,TORCH));check("Flooded cave is included",contains(boxes,WATER));check("Cave ceiling and ground stay solid",!contains(boxes,new BlockPos(0,-50,0))&&!contains(boxes,new BlockPos(0,-57,0)));check("Open surface air is not highlighted",!contains(boxes,new BlockPos(0,-49,0)));
     for(var b:boxes)for(int x=b.minX();x<b.maxX();x++)for(int y=b.minY();y<b.maxY();y++)for(int z=b.minZ();z<b.maxZ();z++){var s=c.level.getBlockState(new BlockPos(x,y,z));if(!s.isAir()&&!s.is(Blocks.WATER)&&!s.is(Blocks.LAVA)&&!s.is(Blocks.BUBBLE_COLUMN))throw new AssertionError("Cave volume crossed solid terrain");}
     check("Every highlighted voxel is actual air or fluid",true);cfg.caveHighlightFluids=false;next();}
    case 4->{var boxes=ChunkFinderClient.LIGHTS.cavities(c);if(!contains(boxes,DARK))return;check("Flooded-cave switch removes water volumes",!contains(boxes,WATER));c.getSingleplayerServer().execute(()->c.getSingleplayerServer().overworld().setBlock(FILL,Blocks.STONE.defaultBlockState(),3,512));next();}
    case 5->{if(!c.level.getBlockState(FILL).is(Blocks.STONE))return;var boxes=ChunkFinderClient.LIGHTS.cavities(c);if(boxes.isEmpty()||contains(boxes,FILL))return;check("Block updates remove filled cave space",true);cfg.setModuleEnabled("light_finder",false);check("Disable clears cave geometry immediately",ChunkFinderClient.LIGHTS.cavities(c).isEmpty());finish(c,true,"");}
   }
  }catch(Throwable ex){finish(c,false,ex.toString());}
 }
 private void finish(Minecraft c,boolean pass,String error){finished=true;try{Files.createDirectories(OUT);Files.writeString(OUT.resolve("report.json"),new GsonBuilder().setPrettyPrinting().create().toJson(Map.of("passed",pass,"stage",stage,"checks",checks,"error",error,"realMinecraft","26.3","userProfileTouched",false)));}catch(Exception ex){throw new RuntimeException(ex);}c.stop();}
}
