import java.util.*;
import br.vpr.fabricacao.assist.Planner;
public class PlannerCheck {
 static Planner.Recipe r(String o,int n,int grid,List<List<String>> i){return new Planner.Recipe(o,o,n,grid,i);}
 static List<List<String>> repeated(String item,int n){return Collections.nCopies(n,List.of(item));}
 public static void main(String[] args){
  var planks=r("planks",4,2,repeated("log",1));var chest=r("chest",1,3,repeated("planks",8));var stick=r("stick",4,2,repeated("planks",2));
  var p=new Planner(List.of(planks,chest,stick));
  assert Planner.max(chest,Map.of("planks",64))==8;
  assert Planner.max(stick,Map.of("planks",64))==128;
  assert p.plan(chest,Map.of("log",2),1,3)!=null;
  assert p.plan(chest,Map.of("log",1),1,3)==null;
  assert p.plan(chest,Map.of("log",2),1,2)==null;
  var alt=r("x",1,2,List.of(List.of("a","b"),List.of("a")));
  assert Planner.max(alt,Map.of("a",1,"b",1))==1;
  assert Planner.max(alt,Map.of("a",1))==0;
  assert Planner.allocate(alt,Map.of("a",1),1).missing()==1;
  var kit=r("kit",1,3,repeated("diamond",24));
  assert Planner.allocate(kit,Map.of("diamond",15),1).missing()==9;
  var reversible=new Planner(List.of(r("a",1,2,repeated("b",1)),r("b",1,2,repeated("a",1))));
  assert reversible.plan(r("a",1,2,repeated("b",1)),Map.of(),1,2)==null;
  System.out.println("10 verificacoes OK");
 }
}
