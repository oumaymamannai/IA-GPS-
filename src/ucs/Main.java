package ucs;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.util.*;

/**
 * Point d'entrée de l'application JavaFX — TP n°7 A* GPS Tunisie.
 *
 * Pour lancer depuis la ligne de commande :
 *   java --module-path /path/to/javafx/lib --add-modules javafx.controls,javafx.fxml -jar tp7.jar
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("MainView.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1100, 750);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());

        primaryStage.setTitle("TP7 — A* GPS Tunisie · Navigation Intelligente");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.show();

        // ── Console CLI parallèle (trace textuelle) ────────────────────────
        lancerDemoConsole();
    }

    /**
     * Démonstration console : exécute A*, UCS et Best-First et affiche la
     * trace de chaque algorithme sur le graphe du TP.
     */
    private static void lancerDemoConsole() {
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║    TP n°7 — Algorithme A*  ·  GPS Tunisie           ║");
        System.out.println("╚══════════════════════════════════════════════════════╝\n");

        Graphe g = Graphe.creerGrapheTP();

        // Heuristiques statiques du TP
        Map<String, Double> hMap = Map.of(
                "Tunis", 400.0, "Sousse", 300.0, "Kairouan", 250.0,
                "Sfax",  230.0, "Gafsa",  100.0, "Tozeur",     0.0
        );
        HeuristicProvider h = ville -> hMap.getOrDefault(ville, 0.0);

        // ── A* (graphe TP) ─────────────────────────────────────────────────
        System.out.println("▶ A* — Graphe de base TP");
        System.out.println("─".repeat(54));
        AStar astar = new AStar(g, h);
        SearchResult rAS = astar.rechercher("Tunis", "Tozeur");
        System.out.println(rAS);

        // ── UCS ───────────────────────────────────────────────────────────
        System.out.println("\n▶ UCS — Uniform Cost Search");
        System.out.println("─".repeat(54));
        UCS ucs = new UCS(g);
        SearchResult rUCS = ucs.rechercher("Tunis", "Tozeur");
        System.out.println(rUCS);

        // ── Best-First ────────────────────────────────────────────────────
        System.out.println("\n▶ Best-First (Greedy)");
        System.out.println("─".repeat(54));
        BestFirstSearch bfs = new BestFirstSearch(g, h);
        SearchResult rBFS = bfs.rechercher("Tunis", "Tozeur");
        System.out.println(rBFS);

        // ── Tableau comparatif ────────────────────────────────────────────
        System.out.println("\n┌──────────────┬──────────────────────────────────┬──────────┬──────────┐");
        System.out.println("│ Algorithme   │ Chemin                           │ Coût(km) │ Explorés │");
        System.out.println("├──────────────┼──────────────────────────────────┼──────────┼──────────┤");
        for (SearchResult r : List.of(rAS, rUCS, rBFS)) {
            System.out.printf("│ %-12s │ %-32s │ %8.0f │ %8d │%n",
                    r.getAlgorithme(),
                    r.cheminFormate().length() > 32
                            ? r.cheminFormate().substring(0, 29) + "..." : r.cheminFormate(),
                    r.getCoutTotal(),
                    r.getNoeudsExplores());
        }
        System.out.println("└──────────────┴──────────────────────────────────┴──────────┴──────────┘");

        // ── Q2b : heuristique inadmissible h(Gafsa)=500 ───────────────────
        System.out.println("\n▶ Q2b — Heuristique inadmissible h(Gafsa)=500");
        System.out.println("─".repeat(54));
        Map<String, Double> hMal = new HashMap<>(hMap);
        hMal.put("Gafsa", 500.0);
        HeuristicProvider hInadmissible = v -> hMal.getOrDefault(v, 0.0);
        AStar astarMal = new AStar(g, hInadmissible);
        astarMal.setTraceActive(false);
        SearchResult rMal = astarMal.rechercher("Tunis", "Tozeur");
        System.out.println(rMal);

        // ── Q4 : Extension graphe (Gabès + El Kef) ───────────────────────
        System.out.println("\n▶ Q4 — Extension graphe (Gabès + El Kef)");
        System.out.println("─".repeat(54));
        Graphe gExt = Graphe.creerGrapheExtension();
        Map<String, Double> hExt = new HashMap<>(hMap);
        hExt.put("Gabes", 180.0); hExt.put("ElKef", 320.0);
        HeuristicProvider hExtP = v -> hExt.getOrDefault(v, 0.0);
        AStar astarExt = new AStar(gExt, hExtP);
        astarExt.setTraceActive(false);
        SearchResult rExt = astarExt.rechercher("Tunis", "Tozeur");
        System.out.println(rExt);

        // ── A* Bidirectionnel (Extension D) ───────────────────────────────
        System.out.println("\n▶ Extension D — A* Bidirectionnel");
        System.out.println("─".repeat(54));
        Graphe gHav = Graphe.creerGrapheTP();
        // Pour la direction inverse, heuristique vers Tunis
        Map<String, Double> hInvMap = Map.of(
                "Tozeur", 400.0, "Gafsa", 350.0, "Sfax", 250.0,
                "Kairouan", 160.0, "Sousse", 140.0, "Tunis", 0.0
        );
        HeuristicProvider hInv = v -> hInvMap.getOrDefault(v, 0.0);
        AStar astarBi = new AStar(gHav, h);
        SearchResult rBi = astarBi.rechercherBidirectionnel("Tunis", "Tozeur", hInv);
        System.out.println(rBi);
    }

    public static void main(String[] args) {
        // Si JavaFX n'est pas disponible, lancer uniquement la démo console
        try {
            launch(args);
        } catch (Exception e) {
            System.out.println("[INFO] JavaFX non disponible — mode console activé");
            lancerDemoConsole();
        }
    }
}