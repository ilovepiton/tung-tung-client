package qa;
import com.google.gson.GsonBuilder;
import dev.amethyst.finder.*;
import dev.amethyst.finder.core.LightSourceType;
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
import java.nio.file.*;
import java.util.*;

/** Real integrated-server blocks and light propagation in a disposable profile. */
public final class LightFinderQa implements ClientModInitializer {
 private static final Path OUT=Path.of(System.getProperty("tung.qa.output"));
 private static final BlockPos TORCH=new BlockPos(2,-56,2),LANTERN=new BlockPos(7,-56,2),NATURAL=new BlockPos(10,-56,10),OFF=new BlockPos(5,-56,7),SURFACE=new BlockPos(2,-49,2);
 private final List<String> checks=new ArrayList<>();private int stage,ticks,entered;private boolean finished;private volatile boolean ready;private volatile String error="";
 private static final class Still extends ClientInput {public void tick(){keyPresses=Input.EMPTY;}}
 public void onInitializeClient(){ClientTickEvents.END_CLIENT_TICK.register(this::tick);}
 private void next(){stage++;entered=ticks;}
 private void check(String label,boolean pass){if(!pass)throw new AssertionError(label);checks.add(label);}
 private void tick(Minecraft c){
  if(finished)return;ticks++;
  try{
   if(!error.isEmpty())throw new AssertionError(error);if(ticks-entered>800)throw new AssertionError("Timeout stage "+stage+" · "+ChunkFinderClient.LIGHTS.status(c));
   if(c.player!=null){c.player.input=new Still();c.gui.setScreen(null);}
   var cfg=ChunkFinderClient.CONFIG;
   switch(stage){
    case 0->{if(!c.isGameLoadFinished())return;cfg.modules.replaceAll((id,on)->false);cfg.enabled=false;cfg.lightFinderRange=32;cfg.lightFinderLimit=128;cfg.lightFinderMaxY=64;cfg.lightFinderMinLevel=10;cfg.lightFinderMode="sources";cfg.lightFinderUnderground=true;cfg.lightFinderTargets=LightSourceType.sanitize(null);c.options.pauseOnLostFocus=false;c.options.renderDistance().set(2);c.getTutorial().setStep(TutorialSteps.NONE);
     c.createWorldOpenFlows().createFreshLevel("LightQA",new LevelSettings("LightQA",GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),true,WorldDataConfiguration.DEFAULT),new WorldOptions(91,false,false),lookup->lookup.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),c.gui.screen());next();}
    case 1->{if(c.player==null||c.getSingleplayerServer()==null)return;c.getSingleplayerServer().execute(()->{try{var server=c.getSingleplayerServer();var level=server.overworld();level.getGameRules().set(GameRules.SPAWN_MOBS,false,server);
     for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)for(int y=-57;y<=-50;y++){boolean shell=x==-12||x==12||z==-12||z==12||y==-57||y==-50;level.setBlock(new BlockPos(x,y,z),(shell?Blocks.STONE:Blocks.AIR).defaultBlockState(),3,512);}
     level.setBlock(TORCH,Blocks.TORCH.defaultBlockState(),3,512);level.setBlock(LANTERN,Blocks.LANTERN.defaultBlockState(),3,512);level.setBlock(NATURAL,Blocks.GLOWSTONE.defaultBlockState(),3,512);level.setBlock(OFF,Blocks.REDSTONE_LAMP.defaultBlockState(),3,512);level.setBlock(SURFACE,Blocks.TORCH.defaultBlockState(),3,512);
     server.getPlayerList().getPlayers().getFirst().teleportTo(level,.5,-56,-3.5,Set.of(),0,0,true);ready=true;
    }catch(Throwable ex){error=ex.toString();}});next();}
    case 2->{if(!ready||!c.level.getBlockState(TORCH).is(Blocks.TORCH)||c.level.getBrightness(LightLayer.BLOCK,TORCH)<10)return;cfg.setModuleEnabled("light_finder",true);next();}
    case 3->{var marks=ChunkFinderClient.LIGHTS.marks(c);if(marks.stream().noneMatch(m->m.pos().equals(TORCH))||marks.stream().noneMatch(m->m.pos().equals(LANTERN)))return;
     check("Received torch and lantern found underground",true);check("Natural glowstone excluded by default",marks.stream().noneMatch(m->m.pos().equals(NATURAL)));check("Unlit redstone lamp excluded",marks.stream().noneMatch(m->m.pos().equals(OFF)));check("Sky-exposed torch excluded",marks.stream().noneMatch(m->m.pos().equals(SURFACE)));check("Source mode does not invent light samples",marks.stream().noneMatch(LightFinder.Mark::hint));
     cfg.lightFinderTargets.put("torch",false);next();}
    case 4->{var marks=ChunkFinderClient.LIGHTS.marks(c);if(marks.stream().noneMatch(m->m.pos().equals(LANTERN)))return;check("Individual torch filter removes torch",marks.stream().noneMatch(m->m.pos().equals(TORCH)));cfg.lightFinderTargets.put("torch",true);cfg.lightFinderMode="light";next();}
    case 5->{var marks=ChunkFinderClient.LIGHTS.marks(c);if(marks.stream().noneMatch(LightFinder.Mark::hint))return;check("Light-signal mode finds real illuminated cave air",marks.stream().filter(LightFinder.Mark::hint).allMatch(m->c.level.getBlockState(m.pos()).isAir()&&c.level.getBrightness(LightLayer.BLOCK,m.pos())>=10));check("Live gold chunk groups exist",!ChunkFinderClient.LIGHTS.chunks(c).isEmpty());
     c.getSingleplayerServer().execute(()->{try{var level=c.getSingleplayerServer().overworld();for(var p:List.of(TORCH,LANTERN,NATURAL,SURFACE))level.setBlock(p,Blocks.AIR.defaultBlockState(),3,512);}catch(Throwable ex){error=ex.toString();}});next();}
    case 6->{if(ticks-entered<80||!c.level.getBlockState(TORCH).isAir()||c.level.getBrightness(LightLayer.BLOCK,TORCH)!=0)return;check("Removed sources and expired light leave no stale markers",ChunkFinderClient.LIGHTS.marks(c).isEmpty());cfg.setModuleEnabled("light_finder",false);check("Off clears markers and chunk highlights immediately",ChunkFinderClient.LIGHTS.marks(c).isEmpty()&&ChunkFinderClient.LIGHTS.chunks(c).isEmpty());finish(c,true,"");}
   }
  }catch(Throwable ex){finish(c,false,ex.toString());}
 }
 private void finish(Minecraft c,boolean pass,String error){finished=true;try{Files.createDirectories(OUT);Files.writeString(OUT.resolve("report.json"),new GsonBuilder().setPrettyPrinting().create().toJson(Map.of("passed",pass,"stage",stage,"checks",checks,"error",error,"realMinecraft","26.3","userProfileTouched",false)));}catch(Exception ex){throw new RuntimeException(ex);}c.stop();}
}
