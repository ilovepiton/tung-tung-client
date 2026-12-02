package dev.amethyst.finder.core;
import org.junit.jupiter.api.Test;import java.util.*;import static org.junit.jupiter.api.Assertions.*;
class CaveGeometryTest {
 @Test void rectangularRoomBecomesOneExactVolume(){var runs=new ArrayList<CaveGeometry.Run>();for(int z=2;z<12;z++)for(int x=1;x<15;x++)runs.add(new CaveGeometry.Run(x,z,-40,-30));assertEquals(List.of(new CaveGeometry.Box(1,-40,2,15,-30,12)),CaveGeometry.merge(runs));}
 @Test void separateTunnelsDoNotFillSolidGaps(){var runs=List.of(new CaveGeometry.Run(0,0,-10,-8),new CaveGeometry.Run(0,0,-5,-3),new CaveGeometry.Run(2,0,-10,-8));var boxes=CaveGeometry.merge(runs);assertEquals(3,boxes.size());assertEquals(6,boxes.stream().mapToInt(CaveGeometry.Box::volume).sum());}
 @Test void irregularCavesPreserveEveryVoxelWithoutOverlap(){var random=new Random(19);for(int trial=0;trial<30;trial++){var runs=new ArrayList<CaveGeometry.Run>();var expected=new HashSet<String>();for(int z=0;z<16;z++)for(int x=0;x<16;x++){int start=-1;for(int y=0;y<=16;y++){boolean air=y<16&&random.nextBoolean();if(air){expected.add(x+","+y+","+z);if(start<0)start=y;}else if(start>=0){runs.add(new CaveGeometry.Run(x,z,start,y));start=-1;}}}var actual=new HashSet<String>();for(var b:CaveGeometry.merge(runs))for(int x=b.minX();x<b.maxX();x++)for(int y=b.minY();y<b.maxY();y++)for(int z=b.minZ();z<b.maxZ();z++)assertTrue(actual.add(x+","+y+","+z),"Overlapping volumes");assertEquals(expected,actual);}}
 @Test void invalidEmptyRunRejected(){assertThrows(IllegalArgumentException.class,()->CaveGeometry.merge(List.of(new CaveGeometry.Run(0,0,1,1))));}
}
