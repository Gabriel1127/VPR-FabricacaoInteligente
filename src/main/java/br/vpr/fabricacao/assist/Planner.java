package br.vpr.fabricacao.assist;
import java.util.*;

/** Pure inventory simulation: never touches a real stack. */
public final class Planner {
    public record Recipe(String id, String output, int amount, int grid, List<List<String>> ingredients) {}
    public record Allocation(int missing, Map<String,Integer> used, Map<String,Integer> absent) {}
    public record Plan(Map<String,Integer> stock, List<String> steps) {}
    private final Map<String,List<Recipe>> producers = new HashMap<>();
    public Planner(List<Recipe> recipes) { for (Recipe r:recipes) producers.computeIfAbsent(r.output(),k->new ArrayList<>()).add(r); }
    private static int count(Map<String,Integer> stock,String id){return stock.getOrDefault(id,0);}
    private static void add(Map<String,Integer> stock,String id,int n){stock.merge(id,n,Integer::sum);}
    // Max-flow: one capacity per item, one demand per ingredient slot. Handles overlapping tags.
    public static Allocation allocate(Recipe r, Map<String,Integer> stock,int batches){
        var keys = new ArrayList<String>();
        for(var options:r.ingredients()) for(String k:options) if(count(stock,k)>0&&!keys.contains(k)) keys.add(k);
        int n=keys.size(), m=r.ingredients().size(), sink=n+m+1, size=sink+1;
        int[][] capacity=new int[size][size];
        for(int i=0;i<n;i++) {capacity[0][i+1]=count(stock,keys.get(i)); for(int j=0;j<m;j++) if(r.ingredients().get(j).contains(keys.get(i))) capacity[i+1][n+1+j]=batches;}
        for(int j=0;j<m;j++) capacity[n+1+j][sink]=batches;
        int flow=0;
        while(true){int[] prev=new int[size]; Arrays.fill(prev,-1); prev[0]=0; var q=new ArrayDeque<Integer>();q.add(0);
            while(!q.isEmpty()&&prev[sink]<0){int a=q.remove(); for(int b=1;b<size;b++) if(prev[b]<0&&capacity[a][b]>0){prev[b]=a;q.add(b);}}
            if(prev[sink]<0)break; int delta=Integer.MAX_VALUE; for(int b=sink;b!=0;b=prev[b])delta=Math.min(delta,capacity[prev[b]][b]);
            for(int b=sink;b!=0;b=prev[b]){int a=prev[b];capacity[a][b]-=delta;capacity[b][a]+=delta;}flow+=delta;
        }
        Map<String,Integer> used=new LinkedHashMap<>(),absent=new LinkedHashMap<>();
        for(int i=0;i<n;i++){int k=count(stock,keys.get(i))-capacity[0][i+1];if(k>0)used.put(keys.get(i),k);}
        for(int j=0;j<m;j++){int k=capacity[n+1+j][sink];if(k>0){String label=String.join(" | ",r.ingredients().get(j));absent.merge(label,k,Integer::sum);}}
        return new Allocation(m*batches-flow,used,absent);
    }
    public static int max(Recipe r,Map<String,Integer> stock){if(r.ingredients().isEmpty())return 0; int lo=0,hi=stock.values().stream().mapToInt(Integer::intValue).sum()/r.ingredients().size(); for(var options:r.ingredients()){int available=0;for(String id:options)available+=count(stock,id);hi=Math.min(hi,available);if(hi==0)return 0;} while(lo<hi){int mid=(lo+hi+1)/2;if(allocate(r,stock,mid).missing()==0)lo=mid;else hi=mid-1;}return lo*r.amount();}
    public Plan plan(Recipe r,Map<String,Integer> stock,int units,int grid){var copy=new HashMap<>(stock); var steps=new ArrayList<String>(); var active=new HashSet<String>(); int[] budget={350}; return craft(r,copy,steps,(units+r.amount()-1)/r.amount(),grid,active,0,budget)?new Plan(copy,steps):null;}
    private boolean craft(Recipe r,Map<String,Integer> stock,List<String> steps,int batches,int grid,Set<String> active,int depth,int[] budget){
        if(r.grid()>grid||r.ingredients().isEmpty()||depth>6||--budget[0]<0||!active.add(r.output()))return false;
        try{var direct=allocate(r,stock,batches); if(direct.missing()==0){direct.used().forEach((id,n)->add(stock,id,-n));}
            else { // Consume one grouped slot at a time; alternatives use rollback, never double count.
                for(var options:r.ingredients()){
                    int left=batches; for(String id:options){int n=Math.min(left,count(stock,id));if(n>0){add(stock,id,-n);left-=n;}if(left==0)break;}
                    if(left>0){boolean ok=false; for(String id:options){if(active.contains(id))continue; for(Recipe sub:producers.getOrDefault(id,List.of())){var snapshot=new HashMap<>(stock);int old=steps.size();int needed=(left+sub.amount()-1)/sub.amount();
                                if(craft(sub,stock,steps,needed,grid,active,depth+1,budget)&&count(stock,id)>=left){add(stock,id,-left);ok=true;break;}
                                stock.clear();stock.putAll(snapshot);while(steps.size()>old)steps.remove(steps.size()-1);if(budget[0]<0)break;
                            }if(ok||budget[0]<0)break;}if(!ok)return false;}
                }
            }
            add(stock,r.output(),batches*r.amount());steps.add(batches*r.amount()+" x "+r.output());return true;
        }finally{active.remove(r.output());}
    }
}
