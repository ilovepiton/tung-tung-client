package dev.amethyst.finder.integration;

import dev.amethyst.finder.ChunkFinderClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Optional public ViaFabricPlus API integration. No translated config-name parsing. */
public final class ServerProtocols {
    private static final Set<String> CHOICES=Set.of("auto","1.21.11","26.2","26.3");
    private static boolean initialized;
    private static String error="";
    private static int retryTicks;
    public static boolean valid(String version){return version!=null&&CHOICES.contains(version);}
    public static String sanitized(String version){return valid(version)?version:"auto";}
    private static boolean installed(){return FabricLoader.getInstance().isModLoaded("viafabricplus");}
    private static Object translation() throws ReflectiveOperationException {
        Object api=Class.forName("com.viaversion.viafabricplus.ViaFabricPlus").getMethod("api").invoke(null);
        return Class.forName("com.viaversion.viafabricplus.api.ViaFabricPlusAPI").getMethod("protocolTranslation").invoke(api);
    }
    private static Class<?> protocolAPI() throws ClassNotFoundException{return Class.forName("com.viaversion.viafabricplus.api.protocoltranslator.ProtocolTranslation");}
    private static Class<?> versionAPI() throws ClassNotFoundException{return Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion");}
    private static void apply(String version) throws ReflectiveOperationException {
        Class<?> api=protocolAPI(),type=versionAPI();
        Object selected=version.equals("auto")?api.getField("AUTO_DETECT_VERSION").get(null):type.getMethod("getClosest",String.class).invoke(null,version);
        if(selected==null)throw new IllegalArgumentException("This server protocol is not supported by the installed adapter.");
        Object translation=translation();api.getMethod("setTargetVersion",type).invoke(translation,selected);
        Object actual=api.getMethod("targetVersion").invoke(translation);
        if(!selected.equals(actual))throw new IllegalStateException("The adapter did not apply the requested server protocol.");
        error="";initialized=true;
    }
    public static void tick(Minecraft client){
        if(initialized||!installed()||client.level!=null||client.getConnection()!=null||client.gui.screen() instanceof ConnectScreen)return;
        if(retryTicks++%20!=0)return;
        try{apply(sanitized(ChunkFinderClient.CONFIG.serverProtocol));}
        catch(ReflectiveOperationException|RuntimeException ex){error="Server version adapter is not ready: "+ex.getClass().getSimpleName();}
    }
    public static void select(Minecraft client,String version){
        if(!valid(version))throw new IllegalArgumentException("Choose Auto, 1.21.11, 26.2 or 26.3.");
        if(client.level!=null||client.getConnection()!=null||client.gui.screen() instanceof ConnectScreen)throw new IllegalStateException("Disconnect and open Multiplayer before changing the server version.");
        if(!installed())throw new IllegalStateException("Install the complete client with ViaFabricPlus first.");
        try{apply(version);}catch(ReflectiveOperationException ex){throw new IllegalStateException("Could not apply the server version through ViaFabricPlus.",ex);}
        ChunkFinderClient.CONFIG.serverProtocol=version;ChunkFinderClient.CONFIG.save();
    }
    public static Map<String,Object> state(){
        Map<String,Object> s=new LinkedHashMap<>();s.put("installed",installed());s.put("controls",true);s.put("ready",initialized);s.put("configured",sanitized(ChunkFinderClient.CONFIG.serverProtocol));s.put("error",error);s.put("client","Minecraft 26.3");
        if(installed())try{Object p=protocolAPI().getMethod("targetVersion").invoke(translation());s.put("selected",versionAPI().getMethod("getName").invoke(p));s.put("protocolId",versionAPI().getMethod("getVersion").invoke(p));}catch(ReflectiveOperationException|RuntimeException ignored){s.put("selected","Adapter starting");}
        return s;
    }
}
