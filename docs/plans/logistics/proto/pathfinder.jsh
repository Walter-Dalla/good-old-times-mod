// Steps the original search (PathFinder.getConnectedRoutingPipes) on a graph of ints.
// Node ids: 0 = start logistics pipe; ROUTED holds the logistics pipes; adj lists neighbours in the six-direction order given.
import java.util.*;
class Search {
  int maxVisited, maxLength; Map<Integer,List<Integer>> adj; Set<Integer> routed; int calls;
  Search(int v, int l, Map<Integer,List<Integer>> a, Set<Integer> r){maxVisited=v;maxLength=l;adj=a;routed=r;}
  Map<Integer,Integer> go(int start, LinkedList<Integer> visited){
    calls++;
    Map<Integer,Integer> found = new HashMap<>();
    if (maxVisited-- < 1) return found;
    if (visited.size() > maxLength || visited.contains(start)) return found;
    if (routed.contains(start) && visited.size() != 0) { found.put(start, visited.size()); return found; }
    visited.add(start);
    for (int n : adj.getOrDefault(start, List.of())) {
      Map<Integer,Integer> r = go(n, new LinkedList<>(visited));
      for (var e : r.entrySet()) if (!found.containsKey(e.getKey()) || e.getValue() < found.get(e.getKey())) found.put(e.getKey(), e.getValue());
    }
    return found;
  }
}
// straight line: 0 - n plain pipes - B ; backFirst = the neighbour list has the previous pipe before the next one
Map<Integer,Integer> line(int n, boolean backFirst){
  Map<Integer,List<Integer>> adj = new HashMap<>();
  int b = n + 1;
  for (int i = 0; i <= b; i++) { List<Integer> l = new ArrayList<>(); if (backFirst) { if (i>0) l.add(i-1); if (i<b) l.add(i+1);} else { if (i<b) l.add(i+1); if (i>0) l.add(i-1);} adj.put(i,l);}
  Search s = new Search(100, 50, adj, Set.of(0, b));
  Map<Integer,Integer> r = s.go(0, new LinkedList<>());
  System.out.println("n=" + n + " backFirst=" + backFirst + " found=" + r + " calls=" + s.calls);
  return r;
}
for (int n : new int[]{0,1,48,49,50}) { line(n,false); line(n,true); }
/exit
