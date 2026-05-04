package ucs;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Graphe pondéré non-orienté représentant le réseau routier tunisien.
 *
 * Chargement CSV :
 *   - chargerPositions("data/villes_positions.csv")  → Ville, lat, lon
 *   - chargerAretes("data/distances.csv")            → from, to, distance
 *
 * Méthodes statiques de fabrique pour les modes sans CSV :
 *   - creerGrapheTP()        → graphe minimal du TP (6 villes)
 *   - creerGrapheExtension() → graphe étendu (toutes les villes tunisiennes)
 */
public class Graphe {

    private final Map<String, List<Edge>>   adjacence = new LinkedHashMap<>();
    private final Map<String, double[]>     positions  = new LinkedHashMap<>();

    // ─────────────────────────────────────────────────────────────────────
    //  Chargement CSV
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Charge les positions géographiques depuis un fichier CSV.
     * Format attendu : Ville,latitude,longitude  (1ère ligne = en-tête ignorée)
     */
    public void chargerPositions(String cheminFichier) throws IOException {
        boolean first = true;
        for (String ligne : lireFichier(cheminFichier)) {
            ligne = ligne.trim();
            if (ligne.isEmpty() || ligne.startsWith("#")) continue;
            if (first) { first = false; continue; } // sauter l'en-tête
            String[] p = ligne.split(",");
            if (p.length < 3) continue;
            try {
                String ville = p[0].trim();
                double lat   = Double.parseDouble(p[1].trim());
                double lon   = Double.parseDouble(p[2].trim());
                positions.put(ville, new double[]{lat, lon});
                adjacence.putIfAbsent(ville, new ArrayList<>());
            } catch (NumberFormatException ignored) { }
        }
    }

    /**
     * Charge les arêtes (connexions routières) depuis un fichier CSV.
     * Format attendu : from,to,distance  (1ère ligne = en-tête ignorée)
     * Le graphe est non-orienté : les deux sens sont ajoutés automatiquement.
     */
    public void chargerAretes(String cheminFichier) throws IOException {
        boolean first = true;
        for (String ligne : lireFichier(cheminFichier)) {
            ligne = ligne.trim();
            if (ligne.isEmpty() || ligne.startsWith("#")) continue;
            if (first) { first = false; continue; } // sauter l'en-tête
            String[] p = ligne.split(",");
            if (p.length < 3) continue;
            try {
                String from  = p[0].trim();
                String to    = p[1].trim();
                double poids = Double.parseDouble(p[2].trim());
                ajouterArete(from, to, poids);
            } catch (NumberFormatException ignored) { }
        }
    }

    /**
     * Alias pour compatibilité avec l'ancien nom utilisé dans certains fichiers.
     */
    public void chargerConnexions(String cheminFichier) throws IOException {
        chargerAretes(cheminFichier);
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Manipulation du graphe
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Ajoute une arête non-orientée (les deux sens).
     */
    public void ajouterArete(String from, String to, double poids) {
        adjacence.computeIfAbsent(from, k -> new ArrayList<>())
                 .add(new Edge(from, to, poids));
        adjacence.computeIfAbsent(to, k -> new ArrayList<>())
                 .add(new Edge(to, from, poids));
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Accesseurs
    // ─────────────────────────────────────────────────────────────────────

    public List<Edge>            getVoisins(String v)  { return adjacence.getOrDefault(v, Collections.emptyList()); }
    public Set<String>           getVilles()           { return adjacence.keySet(); }
    public Map<String, double[]> getPositions()        { return positions; }
    public double[]              getPosition(String v) { return positions.getOrDefault(v, new double[]{0, 0}); }

    // ─────────────────────────────────────────────────────────────────────
    //  Fabriques statiques
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Graphe minimal du TP (6 villes de base : Tunis → Tozeur).
     */
    public static Graphe creerGrapheTP() {
        Graphe g = new Graphe();
        // Positions approximatives (lat, lon)
        g.positions.put("Tunis",    new double[]{36.819, 10.166});
        g.positions.put("Sousse",   new double[]{35.829, 10.637});
        g.positions.put("Kairouan", new double[]{35.678, 10.096});
        g.positions.put("Sfax",     new double[]{34.741, 10.760});
        g.positions.put("Gafsa",    new double[]{34.425,  8.784});
        g.positions.put("Tozeur",   new double[]{33.920,  8.134});

        // Arêtes (non-orientées)
        g.ajouterArete("Tunis",    "Sousse",   140);
        g.ajouterArete("Tunis",    "Kairouan", 165);
        g.ajouterArete("Sousse",   "Kairouan",  58);
        g.ajouterArete("Sousse",   "Sfax",     130);
        g.ajouterArete("Kairouan", "Sfax",     131);
        g.ajouterArete("Kairouan", "Gafsa",    178);
        g.ajouterArete("Sfax",     "Gafsa",    196);
        g.ajouterArete("Gafsa",    "Tozeur",    97);

        return g;
    }

    /**
     * Graphe étendu avec toutes les villes tunisiennes du TP.
     * Utilisé en fallback quand les fichiers CSV ne sont pas disponibles.
     */
    public static Graphe creerGrapheExtension() {
        Graphe g = new Graphe();

        // ── Positions géographiques ──────────────────────────────────────
        g.positions.put("Tunis",     new double[]{36.819, 10.166});
        g.positions.put("Bizerte",   new double[]{37.274,  9.874});
        g.positions.put("Nabeul",    new double[]{36.456, 10.738});
        g.positions.put("Hammamet",  new double[]{36.400, 10.620});
        g.positions.put("Kelibia",   new double[]{36.846, 11.099});
        g.positions.put("Zaghouan",  new double[]{36.403, 10.143});
        g.positions.put("BenArous",  new double[]{36.753, 10.228});
        g.positions.put("Mateur",    new double[]{37.042,  9.664});
        g.positions.put("Beja",      new double[]{36.733,  9.183});
        g.positions.put("Jendouba",  new double[]{36.501,  8.780});
        g.positions.put("AinDraham", new double[]{36.783,  8.683});
        g.positions.put("ElKef",     new double[]{36.183,  8.715});
        g.positions.put("Siliana",   new double[]{36.085,  9.371});
        g.positions.put("Kairouan",  new double[]{35.678, 10.096});
        g.positions.put("Sousse",    new double[]{35.829, 10.637});
        g.positions.put("Monastir",  new double[]{35.778, 10.826});
        g.positions.put("Mahdia",    new double[]{35.505, 11.062});
        g.positions.put("Kasserine", new double[]{35.168,  8.837});
        g.positions.put("Sbeitla",   new double[]{35.238,  9.122});
        g.positions.put("Sfax",      new double[]{34.741, 10.760});
        g.positions.put("Skhira",    new double[]{34.299, 10.070});
        g.positions.put("Gabes",     new double[]{33.888, 10.098});
        g.positions.put("Medenine",  new double[]{33.355, 10.505});
        g.positions.put("Tataouine", new double[]{32.921, 10.451});
        g.positions.put("Zarzis",    new double[]{33.505, 11.112});
        g.positions.put("Gafsa",     new double[]{34.425,  8.784});
        g.positions.put("Tozeur",    new double[]{33.920,  8.134});
        g.positions.put("Kebili",    new double[]{33.705,  8.969});

        // Initialiser les listes d'adjacence pour toutes les villes
        for (String v : g.positions.keySet()) g.adjacence.putIfAbsent(v, new ArrayList<>());

        // ── Arêtes routières ────────────────────────────────────────────
        g.ajouterArete("Tunis",    "Bizerte",   65);
        g.ajouterArete("Tunis",    "Nabeul",    80);
        g.ajouterArete("Tunis",    "Zaghouan",  57);
        g.ajouterArete("Tunis",    "BenArous",  15);
        g.ajouterArete("Bizerte",  "Mateur",    37);
        g.ajouterArete("Nabeul",   "Hammamet",  20);
        g.ajouterArete("Nabeul",   "Kelibia",   30);
        g.ajouterArete("Hammamet", "Sousse",    68);
        g.ajouterArete("Zaghouan", "Kairouan",  81);
        g.ajouterArete("BenArous", "Zaghouan",  45);
        g.ajouterArete("Mateur",   "Beja",      50);
        g.ajouterArete("Beja",     "Jendouba",  60);
        g.ajouterArete("Beja",     "ElKef",     78);
        g.ajouterArete("Jendouba", "AinDraham", 36);
        g.ajouterArete("Jendouba", "ElKef",     79);
        g.ajouterArete("ElKef",    "Siliana",   75);
        g.ajouterArete("ElKef",    "Kasserine", 120);
        g.ajouterArete("Siliana",  "Kairouan",  70);
        g.ajouterArete("Kairouan", "Sousse",    58);
        g.ajouterArete("Kairouan", "Sbeitla",   75);
        g.ajouterArete("Sousse",   "Monastir",  22);
        g.ajouterArete("Monastir", "Mahdia",    40);
        g.ajouterArete("Mahdia",   "Sfax",      80);
        g.ajouterArete("Sfax",     "Skhira",    70);
        g.ajouterArete("Sfax",     "Gabes",     137);
        g.ajouterArete("Gabes",    "Medenine",  78);
        g.ajouterArete("Gabes",    "Gafsa",     115);
        g.ajouterArete("Medenine", "Tataouine", 52);
        g.ajouterArete("Medenine", "Zarzis",    52);
        g.ajouterArete("Gafsa",    "Kasserine", 90);
        g.ajouterArete("Gafsa",    "Tozeur",    97);
        g.ajouterArete("Kasserine","Sbeitla",   32);
        g.ajouterArete("Tozeur",   "Kebili",    96);
        g.ajouterArete("Kebili",   "Gabes",     130);

        return g;
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Heuristique Haversine (GPS)
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Retourne un fournisseur d'heuristique basé sur la distance orthodromique
     * (formule de Haversine) entre deux villes.
     *
     * @param destination la ville d'arrivée
     * @return HeuristicProvider qui calcule la distance à vol d'oiseau
     */
    public HeuristicProvider haversineProvider(String destination) {
        double[] destCoord = positions.get(destination);
        if (destCoord == null) {
            // Fallback : heuristique nulle si destination inconnue
            return ville -> 0.0;
        }
        return ville -> {
            double[] srcCoord = positions.get(ville);
            if (srcCoord == null) return 0.0;
            return haversineDistance(srcCoord[0], srcCoord[1], destCoord[0], destCoord[1]);
        };
    }

    private double haversineDistance(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371; // rayon terrestre en km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon/2) * Math.sin(dLon/2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        return R * c;
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Utilitaire lecture fichier
    // ─────────────────────────────────────────────────────────────────────

    private List<String> lireFichier(String chemin) throws IOException {
        // 1) Chemin absolu/relatif sur disque
        File f = new File(chemin);
        if (f.exists()) return Files.readAllLines(f.toPath());

        // 2) Ressource classpath
        InputStream is = getClass().getResourceAsStream(chemin);
        if (is == null) is = getClass().getResourceAsStream("/" + chemin);
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
                List<String> lines = new ArrayList<>();
                String line;
                while ((line = br.readLine()) != null) lines.add(line);
                return lines;
            }
        }
        throw new IOException("Fichier introuvable : " + chemin);
    }
}