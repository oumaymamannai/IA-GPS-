package ucs;

/**
 * Représente une arête pondérée entre deux villes.
 */
public class Edge {

    private final String source;
    private final String destination;
    private final double weight;

    public Edge(String source, String destination, double weight) {
        this.source      = source;
        this.destination = destination;
        this.weight      = weight;
    }

    public String getSource()      { return source; }
    public String getDestination() { return destination; }
    public double getWeight()      { return weight; }

    @Override
    public String toString() {
        return String.format("%s --(%.0f km)--> %s", source, weight, destination);
    }
}