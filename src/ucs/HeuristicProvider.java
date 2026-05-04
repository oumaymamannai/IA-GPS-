package ucs;

/**
 * Interface pour l'injection d'heuristique dans A*.
 *
 * Justification du choix de conception :
 * En séparant l'heuristique du nœud, on respecte le principe de
 * responsabilité unique (SRP). La classe Node modélise la structure du graphe ;
 * HeuristicProvider modélise la stratégie de guidage. Cela permet :
 *  - de tester A* avec différentes heuristiques sans changer les données
 *  - d'implémenter l'heuristique Haversine (Extension A) sans toucher Node
 *  - de charger les valeurs depuis un fichier CSV (Extension B)
 */
@FunctionalInterface
public interface HeuristicProvider {

    /**
     * Retourne h(n) : estimation du coût restant entre la ville {@code cityId}
     * et la destination.
     *
     * Contrat d'admissibilité : h(n) ≤ coût réel minimal vers la destination.
     */
    double getH(String cityId);
}