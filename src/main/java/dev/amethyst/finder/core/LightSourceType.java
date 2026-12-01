package dev.amethyst.finder.core;
import java.util.*;
/** Source groups are hints, not proof of player placement. */
public enum LightSourceType {
 TORCH("Torches",true,"torch","wall_torch"), LANTERN("Lanterns",true,"lantern"), SOUL("Soul lights",true,"soul_torch","soul_wall_torch","soul_lantern"),
 CAMPFIRE("Campfires",true,"campfire","soul_campfire"), REDSTONE("Redstone lights",true,"redstone_torch","redstone_wall_torch","redstone_lamp"),
 GLOWSTONE("Glowstone",false,"glowstone"), SEA_LANTERN("Sea lanterns",true,"sea_lantern"), SHROOMLIGHT("Shroomlights",false,"shroomlight"),
 BEACON("Beacons",true,"beacon"), END_ROD("End rods",true,"end_rod"), FROGLIGHT("Froglights",true,"ochre_froglight","verdant_froglight","pearlescent_froglight"), JACK_O_LANTERN("Jack o’lanterns",true,"jack_o_lantern");
 public final String label;public final boolean selectedByDefault;private final Set<String> blocks;
 LightSourceType(String label,boolean selected,String...blocks){this.label=label;selectedByDefault=selected;this.blocks=Set.of(blocks);}
 public String id(){return name().toLowerCase(Locale.ROOT);}
 public static LightSourceType find(String block){if(block==null)return null;if(block.startsWith("minecraft:"))block=block.substring(10);if(block.contains(":"))return null;for(var t:values())if(t.blocks.contains(block))return t;return null;}
 public static Map<String,Boolean> sanitize(Map<String,Boolean> input){var m=new LinkedHashMap<String,Boolean>();for(var t:values())m.put(t.id(),input!=null&&input.containsKey(t.id())?Boolean.TRUE.equals(input.get(t.id())):t.selectedByDefault);return m;}
 public static boolean validId(String id){return Arrays.stream(values()).anyMatch(t->t.id().equals(id));}
}
