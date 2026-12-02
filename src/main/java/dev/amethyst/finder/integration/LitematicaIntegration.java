package dev.amethyst.finder.integration;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Controls the separately distributed original mod through its public configuration API. */
public final class LitematicaIntegration {
    private static final Set<String> FLAGS=Set.of("ENABLE_RENDERING","ENABLE_SCHEMATIC_RENDERING","ENABLE_PLACEMENT_BOXES_RENDERING");
    private LitematicaIntegration() {}
    public static boolean installed(){return FabricLoader.getInstance().isModLoaded("litematica")&&FabricLoader.getInstance().isModLoaded("malilib");}
    private static Object option(String field) throws ReflectiveOperationException {
        return Class.forName("fi.dy.masa.litematica.config.Configs$Visuals").getField(field).get(null);
    }
    private static boolean flag(String field) throws ReflectiveOperationException {
        return (boolean)option(field).getClass().getMethod("getBooleanValue").invoke(option(field));
    }
    public static Map<String,Object> state(){
        Map<String,Object>s=new LinkedHashMap<>();s.put("installed",installed());s.put("ready",false);
        for(String id: new String[]{"litematica","malilib"})FabricLoader.getInstance().getModContainer(id).ifPresent(m->s.put(id+"Version",m.getMetadata().getVersion().getFriendlyString()));
        if(installed())try{
            s.put("rendering",flag("ENABLE_RENDERING"));s.put("schematic",flag("ENABLE_SCHEMATIC_RENDERING"));s.put("boxes",flag("ENABLE_PLACEMENT_BOXES_RENDERING"));
            Object alpha=option("GHOST_BLOCK_ALPHA");s.put("opacity",alpha.getClass().getMethod("getDoubleValue").invoke(alpha));s.put("ready",true);
        }catch(ReflectiveOperationException|RuntimeException ex){s.put("error","The installed Litematica API is not compatible. Install the complete Tung Tung update.");}
        return s;
    }
    public static void command(Minecraft client,String op,String field,Boolean enabled,Double value){
        if(!installed())throw new IllegalStateException("Install the complete client with Litematica and MaLiLib, then restart Minecraft.");
        try{
            if(op.equals("menu")||op.equals("placements")||op.equals("load")){
                String name=switch(op){case "placements"->"GuiSchematicPlacementsList";case "load"->"GuiSchematicLoad";default->"GuiMainMenu";};
                Screen screen=(Screen)Class.forName("fi.dy.masa.litematica.gui."+name).getConstructor().newInstance();
                Class.forName("fi.dy.masa.malilib.gui.GuiBase").getMethod("openGui",Screen.class).invoke(null,screen);
            }else if(op.equals("setting")){
                Object config;
                if(FLAGS.contains(field)&&enabled!=null){config=option(field);config.getClass().getMethod("setBooleanValue",boolean.class).invoke(config,enabled);}
                else if(field.equals("GHOST_BLOCK_ALPHA")&&value!=null&&Double.isFinite(value)&&value>=0.05&&value<=1){config=option(field);config.getClass().getMethod("setDoubleValue",double.class).invoke(config,value);}
                else throw new IllegalArgumentException("Choose a rendering switch or opacity between 5% and 100%.");
                Class.forName("fi.dy.masa.litematica.config.Configs").getMethod("saveToFile").invoke(null);
            }else throw new IllegalArgumentException("Unknown Litematica action.");
        }catch(ReflectiveOperationException ex){
            Throwable cause=ex instanceof InvocationTargetException&&ex.getCause()!=null?ex.getCause():ex;
            throw new IllegalStateException("Litematica could not apply this action: "+cause.getClass().getSimpleName(),cause);
        }
    }
}
