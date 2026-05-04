package ucs;

import java.util.*;

/**
 * Implémentation de l'algorithme A* avec trace console (Tâches 2, 3, 4).
 *
 * Structures :
 *  - Open list  : PriorityQueue<Node> ordonnée par f(n) croissant
 *  - Closed list : LinkedHashSet<String> (préserve l'ordre d'insertion pour l'affichage)
 *
 * L'heuristique est injectée via HeuristicProvider (voir Graphe.java / HeuristicProvider.java).
 */
public class AStar {

    private final Graphe             graphe;
    private final HeuristicProvider  heuristique;
    private       boolean            traceActive = true;

    public AStar(Graphe graphe, HeuristicProvider heuristique) {
        this.graphe      = graphe;
        this.heuristique = heuristique;
    }

    public void setTraceActive(boolean active) { this.traceActive = active; }

    // ─────────────────────────────────────────────────────────────────────
    //  Méthode principale
    // ─────────────────────────────────────────────────────────────────────

    public SearchResult rechercher(String depart, String arrivee) {

        // Map ville → Node courant (permet de mettre à jour g si on trouve un meilleur chemin)
        Map<String, Node> noeudsMap = new HashMap<>();

        // Fonction utilitaire : récupère ou crée un Node
        java.util.function.Function<String, Node> getNode = ville -> {
            noeudsMap.putIfAbsent(ville, new Node(ville));
            return noeudsMap.get(ville);
        };

        // Open list : PriorityQueue par f(n)
        PriorityQueue<Node> openList = new PriorityQueue<>();

        // Closed list : ensemble des villes définitivement explorées
        Set<String> closedList = new LinkedHashSet<>();

        // Initialisation du nœud de départ
        Node nDepart = getNode.apply(depart);
        nDepart.setG(0);
        double hDepart = heuristique.getH(depart);
        nDepart.setF(hDepart);
        openList.add(nDepart);

        int iteration = 0;

        while (!openList.isEmpty()) {
            iteration++;

            // 1. Extraire le nœud de plus faible f(n)
            Node courant = openList.poll();

            // Si déjà exploré (un doublon peut exister en PQ), on saute
            if (closedList.contains(courant.getId())) continue;

            // Affichage de la trace (Tâche 3)
            if (traceActive) afficherIteration(iteration, courant, openList, closedList);

            // 2. Destination atteinte → reconstruction du chemin
            if (courant.getId().equals(arrivee)) {
                return construireResultat(courant, closedList.size() + 1); // +1 = destination
            }

            // 3. Ajouter à la closed list
            closedList.add(courant.getId());

            // 4. Développer les voisins
            for (Edge arete : graphe.getVoisins(courant.getId())) {
                String voisinId = arete.getDestination();

                if (closedList.contains(voisinId)) continue;

                double gNew = courant.getG() + arete.getWeight();

                Node voisin = getNode.apply(voisinId);

                if (gNew < voisin.getG()) {
                    double h = heuristique.getH(voisinId);
                    voisin.setG(gNew);
                    voisin.setF(gNew + h);
                    voisin.setParent(courant);
                    openList.add(voisin); // on insère un nouveau nœud mis à jour
                }
            }
        }

        // Aucun chemin trouvé
        if (traceActive) System.out.println("Aucun chemin trouvé de " + depart + " à " + arrivee);
        return new SearchResult("A*", Collections.emptyList(), Double.MAX_VALUE, closedList.size());
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Version bidirectionnelle A* (Extension D)
    // ─────────────────────────────────────────────────────────────────────

    /**
     * A* bidirectionnel : recherche simultanée depuis source ET destination.
     * On se rencontre au milieu, réduisant les nœuds développés d'environ √N.
     *
     * Heuristique destination→source : doit être fournie séparément.
     */
    public SearchResult rechercherBidirectionnel(String depart, String arrivee,
                                                  HeuristicProvider heurInverse) {
        Map<String, Node> mapAvant   = new HashMap<>();
        Map<String, Node> mapArriere = new HashMap<>();

        java.util.function.Function<String, Node> getAvant   = v -> { mapAvant.putIfAbsent(v,   new Node(v)); return mapAvant.get(v);   };
        java.util.function.Function<String, Node> getArriere = v -> { mapArriere.putIfAbsent(v, new Node(v)); return mapArriere.get(v); };

        PriorityQueue<Node> openAvant   = new PriorityQueue<>();
        PriorityQueue<Node> openArriere = new PriorityQueue<>();
        Set<String> closedAvant   = new LinkedHashSet<>();
        Set<String> closedArriere = new LinkedHashSet<>();

        Node nDepart = getAvant.apply(depart);
        nDepart.setG(0); nDepart.setF(heuristique.getH(depart));
        openAvant.add(nDepart);

        Node nArrivee = getArriere.apply(arrivee);
        nArrivee.setG(0); nArrivee.setF(heurInverse.getH(arrivee));
        openArriere.add(nArrivee);

        String pointRencontre = null;
        double meilleurCout   = Double.MAX_VALUE;
        int    noeudsExplores = 0;

        while (!openAvant.isEmpty() && !openArriere.isEmpty()) {

            // Avant
            if (!openAvant.isEmpty()) {
                Node c = openAvant.poll();
                if (!closedAvant.contains(c.getId())) {
                    closedAvant.add(c.getId());
                    noeudsExplores++;

                    if (closedArriere.contains(c.getId())) {
                        double cout = c.getG() + mapArriere.get(c.getId()).getG();
                        if (cout < meilleurCout) {
                            meilleurCout    = cout;
                            pointRencontre  = c.getId();
                        }
                    }
                    for (Edge e : graphe.getVoisins(c.getId())) {
                        if (closedAvant.contains(e.getDestination())) continue;
                        double gNew = c.getG() + e.getWeight();
                        Node v = getAvant.apply(e.getDestination());
                        if (gNew < v.getG()) {
                            v.setG(gNew);
                            v.setF(gNew + heuristique.getH(e.getDestination()));
                            v.setParent(c);
                            openAvant.add(v);
                        }
                    }
                }
            }

            // Arrière
            if (!openArriere.isEmpty()) {
                Node c = openArriere.poll();
                if (!closedArriere.contains(c.getId())) {
                    closedArriere.add(c.getId());
                    noeudsExplores++;

                    if (closedAvant.contains(c.getId())) {
                        double cout = mapAvant.get(c.getId()).getG() + c.getG();
                        if (cout < meilleurCout) {
                            meilleurCout   = cout;
                            pointRencontre = c.getId();
                        }
                    }
                    for (Edge e : graphe.getVoisins(c.getId())) {
                        if (closedArriere.contains(e.getDestination())) continue;
                        double gNew = c.getG() + e.getWeight();
                        Node v = getArriere.apply(e.getDestination());
                        if (gNew < v.getG()) {
                            v.setG(gNew);
                            v.setF(gNew + heurInverse.getH(e.getDestination()));
                            v.setParent(c);
                            openArriere.add(v);
                        }
                    }
                }
            }

            // Condition d'arrêt : le meilleur nœud des deux listes > meilleurCout
            double fMin = Double.MAX_VALUE;
            if (!openAvant.isEmpty())   fMin = Math.min(fMin, openAvant.peek().getF());
            if (!openArriere.isEmpty()) fMin = Math.min(fMin, openArriere.peek().getF());
            if (pointRencontre != null && fMin >= meilleurCout) break;
        }

        if (pointRencontre == null)
            return new SearchResult("A* Bidir.", Collections.emptyList(), Double.MAX_VALUE, noeudsExplores);

        // Reconstruction : avant (depart → rencontre) + arrière inversé
        List<String> chemin = new ArrayList<>();
        Node n = mapAvant.get(pointRencontre);
        while (n != null) { chemin.add(0, n.getId()); n = n.getParent(); }

        n = mapArriere.get(pointRencontre).getParent();
        while (n != null) { chemin.add(n.getId()); n = n.getParent(); }

        if (traceActive) {
            System.out.printf("=== A* Bidirectionnel ===%n");
            System.out.printf("Point de rencontre : %s%n", pointRencontre);
            System.out.printf("Chemin : %s%n", String.join(" → ", chemin));
            System.out.printf("Coût   : %.0f km%n", meilleurCout);
            System.out.printf("Nœuds explorés : %d%n%n", noeudsExplores);
        }

        return new SearchResult("A* Bidir.", chemin, meilleurCout, noeudsExplores);
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Méthodes utilitaires privées
    // ─────────────────────────────────────────────────────────────────────

    private SearchResult construireResultat(Node destination, int noeudsExplores) {
        List<String> chemin = new ArrayList<>();
        Node n = destination;
        while (n != null) {
            chemin.add(0, n.getId());
            n = n.getParent();
        }
        double cout = destination.getG();

        if (traceActive) {
            System.out.println("\n══════════════════════════════════════════════════");
            System.out.printf("  Chemin optimal  : %s%n", String.join(" → ", chemin));
            System.out.printf("  Coût total      : %.0f km%n", cout);
            System.out.printf("  Nœuds explorés  : %d%n", noeudsExplores);
            System.out.println("══════════════════════════════════════════════════\n");
        }

        return new SearchResult("A*", chemin, cout, noeudsExplores);
    }

    private void afficherIteration(int iter, Node courant,
                                   PriorityQueue<Node> open, Set<String> closed) {
        System.out.printf("%n=== Itération %d ===%n", iter);
        System.out.printf("Nœud courant : %s | g=%.0f h=%.0f f=%.0f%n",
                courant.getId(), courant.getG(),
                heuristique.getH(courant.getId()), courant.getF());

        // Open list (copie pour affichage)
        List<Node> openCopie = new ArrayList<>(open);
        openCopie.sort(Comparator.comparingDouble(Node::getF));
        System.out.print("Open list    : [");
        for (int i = 0; i < openCopie.size(); i++) {
            Node n = openCopie.get(i);
            System.out.printf("%s(f=%.0f)", n.getId(), n.getF());
            if (i < openCopie.size() - 1) System.out.print(", ");
        }
        System.out.println("]");

        System.out.printf("Closed list  : %s%n", closed);
    }
}