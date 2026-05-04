package ucs;

import java.util.List;

/**
 * Résultat d'une exécution d'algorithme de recherche.
 */
public class SearchResult {

    private final List<String> chemin;
    private final double       coutTotal;
    private final int          noeudsExplores;
    private final String       algorithme;

    public SearchResult(String algorithme, List<String> chemin,
                        double coutTotal, int noeudsExplores) {
        this.algorithme     = algorithme;
        this.chemin         = chemin;
        this.coutTotal      = coutTotal;
        this.noeudsExplores = noeudsExplores;
    }

    public List<String> getChemin()       { return chemin; }
    public double       getCoutTotal()    { return coutTotal; }
    public int          getNoeudsExplores(){ return noeudsExplores; }
    public String       getAlgorithme()   { return algorithme; }

    public String cheminFormate() {
        if (chemin == null || chemin.isEmpty()) return "Aucun chemin trouvé";
        return String.join(" → ", chemin);
    }

    @Override
    public String toString() {
        return String.format(
            "=== Résultat %s ===\n" +
            "  Chemin         : %s\n" +
            "  Coût total     : %.0f km\n" +
            "  Nœuds explorés : %d",
            algorithme, cheminFormate(), coutTotal, noeudsExplores
        );
    }
}