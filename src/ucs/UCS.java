package ucs;

import java.util.*;

/**
 * Uniform Cost Search (Dijkstra).
 * Optimal, aveugle à la destination (h(n) = 0 pour tout n).
 */
public class UCS {

    private final Graphe  graphe;
    private       boolean traceActive = false;

    public UCS(Graphe graphe) { this.graphe = graphe; }
    public void setTraceActive(boolean b) { this.traceActive = b; }

    public SearchResult rechercher(String depart, String arrivee) {

        Map<String, Node> noeudsMap = new HashMap<>();
        java.util.function.Function<String, Node> getNode = v -> {
            noeudsMap.putIfAbsent(v, new Node(v));
            return noeudsMap.get(v);
        };

        PriorityQueue<Node> openList   = new PriorityQueue<>(Comparator.comparingDouble(Node::getG));
        Set<String>         closedList = new LinkedHashSet<>();

        Node nDepart = getNode.apply(depart);
        nDepart.setG(0);
        nDepart.setF(0);
        openList.add(nDepart);

        int iteration = 0;

        while (!openList.isEmpty()) {
            Node courant = openList.poll();
            if (closedList.contains(courant.getId())) continue;

            iteration++;
            if (traceActive) {
                System.out.printf("[UCS] Itération %d | Courant : %s g=%.0f%n",
                        iteration, courant.getId(), courant.getG());
            }

            if (courant.getId().equals(arrivee)) {
                return construireResultat("UCS", courant, closedList.size() + 1);
            }

            closedList.add(courant.getId());

            for (Edge e : graphe.getVoisins(courant.getId())) {
                if (closedList.contains(e.getDestination())) continue;
                double gNew = courant.getG() + e.getWeight();
                Node v = getNode.apply(e.getDestination());
                if (gNew < v.getG()) {
                    v.setG(gNew);
                    v.setF(gNew);
                    v.setParent(courant);
                    openList.add(v);
                }
            }
        }

        return new SearchResult("UCS", Collections.emptyList(), Double.MAX_VALUE, closedList.size());
    }

    private SearchResult construireResultat(String nom, Node dest, int explores) {
        List<String> chemin = new ArrayList<>();
        Node n = dest;
        while (n != null) { chemin.add(0, n.getId()); n = n.getParent(); }
        return new SearchResult(nom, chemin, dest.getG(), explores);
    }
}
