package ucs;

import java.util.*;

/**
 * Best-First Search (Greedy) — guidé uniquement par h(n).
 * Rapide mais non optimal (peut trouver un chemin sous-optimal).
 */
public class BestFirstSearch {

    private final Graphe            graphe;
    private final HeuristicProvider heuristique;
    private       boolean           traceActive = false;

    public BestFirstSearch(Graphe graphe, HeuristicProvider heuristique) {
        this.graphe      = graphe;
        this.heuristique = heuristique;
    }

    public void setTraceActive(boolean b) { this.traceActive = b; }

    public SearchResult rechercher(String depart, String arrivee) {

        Map<String, Node> noeudsMap = new HashMap<>();
        java.util.function.Function<String, Node> getNode = v -> {
            noeudsMap.putIfAbsent(v, new Node(v));
            return noeudsMap.get(v);
        };

        // Ordonne uniquement par h(n)
        PriorityQueue<Node> openList = new PriorityQueue<>(
                Comparator.comparingDouble(n -> heuristique.getH(n.getId())));
        Set<String> closedList = new LinkedHashSet<>();

        Node nDepart = getNode.apply(depart);
        nDepart.setG(0);
        nDepart.setF(heuristique.getH(depart));
        openList.add(nDepart);

        int iteration = 0;

        while (!openList.isEmpty()) {
            Node courant = openList.poll();
            if (closedList.contains(courant.getId())) continue;

            iteration++;
            if (traceActive) {
                System.out.printf("[BFS-Greedy] Itération %d | Courant : %s h=%.0f%n",
                        iteration, courant.getId(), heuristique.getH(courant.getId()));
            }

            if (courant.getId().equals(arrivee)) {
                return construireResultat(courant, closedList.size() + 1);
            }

            closedList.add(courant.getId());

            for (Edge e : graphe.getVoisins(courant.getId())) {
                String vId = e.getDestination();
                if (closedList.contains(vId)) continue;
                Node v = getNode.apply(vId);
                if (!closedList.contains(vId)) {
                    double gNew = courant.getG() + e.getWeight();
                    if (gNew < v.getG()) {
                        v.setG(gNew);
                        v.setF(gNew + heuristique.getH(vId));
                        v.setParent(courant);
                        openList.add(v);
                    }
                }
            }
        }

        return new SearchResult("Best-First", Collections.emptyList(), Double.MAX_VALUE, closedList.size());
    }

    private SearchResult construireResultat(Node dest, int explores) {
        List<String> chemin = new ArrayList<>();
        Node n = dest;
        while (n != null) { chemin.add(0, n.getId()); n = n.getParent(); }
        return new SearchResult("Best-First", chemin, dest.getG(), explores);
    }
}