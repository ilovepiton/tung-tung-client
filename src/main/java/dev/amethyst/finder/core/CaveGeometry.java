package dev.amethyst.finder.core;
import java.util.*;
/** Lossless merging of vertical cavity runs. Bounds are exclusive at the maximum. */
public final class CaveGeometry {
 public record Box(int minX,int minY,int minZ,int maxX,int maxY,int maxZ){
  public int volume(){return (maxX-minX)*(maxY-minY)*(maxZ-minZ);}
  public Box offset(int x,int z){return new Box(minX+x,minY,minZ+z,maxX+x,maxY,maxZ+z);}
 }
 public record Run(int x,int z,int low,int high){}
 private record Row(int z,int low,int high){}
 private record Strip(int x0,int x1,int low,int high){}
 public static List<Box> merge(List<Run> runs){
  Map<Row,SortedSet<Integer>> rows=new LinkedHashMap<>();
  for(var r:runs){if(r.high<=r.low)throw new IllegalArgumentException("Empty cave run");rows.computeIfAbsent(new Row(r.z,r.low,r.high),k->new TreeSet<>()).add(r.x);}
  Map<Strip,SortedSet<Integer>> strips=new LinkedHashMap<>();
  for(var e:rows.entrySet()){
   Integer start=null,last=null;var r=e.getKey();
   for(int x:e.getValue()){if(start!=null&&x!=last+1){strips.computeIfAbsent(new Strip(start,last+1,r.low,r.high),k->new TreeSet<>()).add(r.z);start=null;}if(start==null)start=x;last=x;}
   if(start!=null)strips.computeIfAbsent(new Strip(start,last+1,r.low,r.high),k->new TreeSet<>()).add(r.z);
  }
  List<Box> result=new ArrayList<>();
  for(var e:strips.entrySet()){
   Integer start=null,last=null;var s=e.getKey();
   for(int z:e.getValue()){if(start!=null&&z!=last+1){result.add(new Box(s.x0,s.low,start,s.x1,s.high,last+1));start=null;}if(start==null)start=z;last=z;}
   if(start!=null)result.add(new Box(s.x0,s.low,start,s.x1,s.high,last+1));
  }return List.copyOf(result);
 }
}
