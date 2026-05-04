package ucs;

import java.util.Objects;

/**
 * Représente un nœud dans le graphe de recherche A*.
 *
 * Conception : h(n) n'est PAS stocké en dur dans la classe.
 * La valeur heuristique est injectée depuis une source externe (HeuristicProvider).
 * Cela permet de changer l'heuristique sans modifier la structure du graphe,
 * respectant le principe Open/Closed et facilitant les tests unitaires.
 */
public class Node implements Comparable<Node> {

    private final String id;   // Nom de la ville
    private double g;          // Coût réel depuis la source
    private double f;          // f(n) = g(n) + h(n)
    private Node parent;       // Nœud parent dans le chemin reconstruit

    public Node(String id) {
        this.id = id;
        this.g = Double.MAX_VALUE;
        this.f = Double.MAX_VALUE;
        this.parent = null;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────

    public String getId()           { return id; }
    public double getG()            { return g; }
    public double getF()            { return f; }
    public Node   getParent()       { return parent; }

    public void setG(double g)      { this.g = g; }
    public void setF(double f)      { this.f = f; }
    public void setParent(Node p)   { this.parent = p; }

    // ── Comparable : ordonne par f(n) croissant pour la PriorityQueue ─────

    @Override
    public int compareTo(Node other) {
        return Double.compare(this.f, other.f);
    }

    // ── equals / hashCode basés uniquement sur l'id ───────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Node)) return false;
        return Objects.equals(id, ((Node) o).id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return String.format("%s(g=%.0f,f=%.0f)", id, g, f);
    }
}