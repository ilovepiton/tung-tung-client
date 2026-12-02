package dev.amethyst.finder;
import dev.amethyst.finder.core.LightSourceType;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class LightSourceTypeTest {
 @Test void aliasesAndNamespaces(){assertEquals(LightSourceType.TORCH,LightSourceType.find("minecraft:wall_torch"));assertEquals(LightSourceType.SOUL,LightSourceType.find("soul_wall_torch"));assertEquals(LightSourceType.FROGLIGHT,LightSourceType.find("pearlescent_froglight"));assertNull(LightSourceType.find("other:torch"));assertNull(LightSourceType.find("lava"));assertNull(LightSourceType.find(null));}
 @Test void defaultsReduceNaturalSourcesAndKeepUserChoices(){var d=LightSourceType.sanitize(Map.of("torch",false,"bogus",true));assertEquals(12,d.size());assertFalse(d.get("torch"));assertTrue(d.get("lantern"));assertFalse(d.get("glowstone"));assertFalse(d.get("shroomlight"));assertFalse(d.containsKey("bogus"));}
 @Test void persistedControlsAreBounded(){var c=new FinderConfig();c.lightFinderRange=9999;c.lightFinderLimit=9999;c.lightFinderMaxY=-999;c.lightFinderMinLevel=99;c.lightFinderMode="bad";c.lightFinderTargets=null;c.sanitize();assertEquals(256,c.lightFinderRange);assertEquals(128,c.lightFinderLimit);assertEquals(320,c.lightFinderMaxY);assertEquals(15,c.lightFinderMinLevel);assertEquals("caves",c.lightFinderMode);assertEquals(12,c.lightFinderTargets.size());}
}
