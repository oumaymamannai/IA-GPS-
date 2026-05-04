package ucs;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.net.URL;
import java.util.*;

/**
 * Contrôleur TP n°7 — A* GPS Tunisie.
 *
 * ■ Mode AUTO      : animation temporisée (slider)
 * ■ Mode PAS-À-PAS : bouton "Étape suivante"
 * ■ Console DROITE : open list (triée f), closed list numérotée, log
 * ■ Numéros ① sur la carte = ordre réel d'exploration A*
 */
public class MainController implements Initializable {

    // ── FXML ──────────────────────────────────────────────────────────────
    @FXML private Canvas           mapCanvas;
    @FXML private TextArea         traceArea;
    @FXML private ComboBox<String> cbDepart;
    @FXML private ComboBox<String> cbArrivee;
    @FXML private ComboBox<String> cbAlgorithme;
    @FXML private ComboBox<String> cbHeuristique;
    @FXML private Button           btnLancer;
    @FXML private Button           btnSuivant;
    @FXML private Button           btnReset;
    @FXML private Button           btnClearConsole;
    @FXML private Label            lblResultat;
    @FXML private Label            lblCout;
    @FXML private Label            lblNoeudsClosed;
    @FXML private Slider           sldVitesse;
    @FXML private RadioButton      rbAuto;
    @FXML private RadioButton      rbManuel;
    @FXML private VBox             vitesseBox;
    @FXML private Label            lblIterCourante;
    @FXML private Label            lblNoeudCourant;
    @FXML private Label            lblOpenCount;
    @FXML private VBox             openListBox;
    @FXML private VBox             closedListBox;
    @FXML private Button btnCalibrer;
    private boolean modeCalibrage = false;
    // ── Graphe + image ────────────────────────────────────────────────────
    private Graphe graphe;
    private Image  tunisieImage;

    // ── Positions manuelles sur terre ferme (calibrées sur tunisie.png) ──
    private final Map<String, double[]> posCanvas = new LinkedHashMap<>() {{
        put("Bizerte",   new double[]{0.52, 0.055});
        put("Mateur",    new double[]{0.43, 0.100});
        put("AinDraham", new double[]{0.21, 0.135});
        put("Beja",      new double[]{0.31, 0.135});
        put("Jendouba",  new double[]{0.25, 0.185});
        put("Tunis",     new double[]{0.58, 0.105});
        put("BenArous",  new double[]{0.61, 0.135});
        put("Kelibia",   new double[]{0.72, 0.150});
        put("Nabeul",    new double[]{0.66, 0.200});
        put("Hammamet",  new double[]{0.63, 0.240});
        put("Zaghouan",  new double[]{0.55, 0.220});
        put("ElKef",     new double[]{0.27, 0.270});
        put("Siliana",   new double[]{0.43, 0.300});
        put("Kairouan",  new double[]{0.55, 0.375});
        put("Sousse",    new double[]{0.63, 0.360});
        put("Monastir",  new double[]{0.63, 0.410});
        put("Kasserine", new double[]{0.32, 0.440});
        put("Sbeitla",   new double[]{0.39, 0.455});
        put("Mahdia",    new double[]{0.65, 0.465});
        put("Sfax",      new double[]{0.59, 0.550});
        put("Gafsa",     new double[]{0.32, 0.600});
        put("Skhira",    new double[]{0.54, 0.618});
        put("Kebili",    new double[]{0.41, 0.710});
        put("Tozeur",    new double[]{0.23, 0.678});
        put("Gabes",     new double[]{0.56, 0.678});
        put("Medenine",  new double[]{0.61, 0.768});
        put("Zarzis",    new double[]{0.66, 0.718});
        put("Tataouine", new double[]{0.56, 0.838});
    }};

    // ── Heuristiques TP (vers Tozeur) ─────────────────────────────────────
    private final Map<String, Double> hTP = new HashMap<>() {{
        put("Tunis",400.0);put("Bizerte",430.0);put("Nabeul",370.0);
        put("Hammamet",355.0);put("Zaghouan",370.0);put("BenArous",395.0);
        put("Mateur",445.0);put("Beja",425.0);put("Jendouba",415.0);
        put("AinDraham",435.0);put("ElKef",315.0);put("Siliana",295.0);
        put("Kairouan",250.0);put("Sousse",295.0);put("Monastir",285.0);
        put("Mahdia",275.0);put("Sfax",225.0);put("Skhira",195.0);
        put("Gabes",175.0);put("Medenine",205.0);put("Tataouine",235.0);
        put("Zarzis",215.0);put("Gafsa",100.0);put("Kasserine",195.0);
        put("Sbeitla",215.0);put("Tozeur",0.0);put("Kebili",98.0);
        put("Kelibia",395.0);
    }};

    // ── État animation ─────────────────────────────────────────────────────
    private Timeline         autoTimeline;
    private List<StepFrame>  frames     = new ArrayList<>();
    private int              frameIdx   = 0;
    private boolean          enCours    = false;
    private SearchResult     finalResult;

    // ── État visuel carte ──────────────────────────────────────────────────
    private List<String>          cheminOptimal  = new ArrayList<>();
    private Map<String, Integer>  exploredOrder  = new LinkedHashMap<>(); // ville → numéro

    // ─────────────────────────────────────────────────────────────────────
    //  initialize
    // ─────────────────────────────────────────────────────────────────────

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        // Image de fond
        try {
            tunisieImage = new Image(getClass().getResourceAsStream("tunisie.png"));
        } catch (Exception e) {
            System.err.println("[WARN] tunisie.png introuvable");
        }

        // Graphe
        chargerGraphe();

        // ComboBox
        List<String> villes = new ArrayList<>(posCanvas.keySet());
        cbDepart.getItems().addAll(villes);
        cbArrivee.getItems().addAll(villes);
        cbDepart.setValue("Tunis");
        cbArrivee.setValue("Tozeur");
        cbAlgorithme.getItems().addAll("A*", "UCS", "Best-First", "A* Bidirectionnel");
        cbAlgorithme.setValue("A*");
        cbHeuristique.getItems().addAll("Statique (TP)", "Haversine (GPS)");
        cbHeuristique.setValue("Statique (TP)");

        // ToggleGroup créé ici (évite l'injection FXML du ToggleGroup)
        ToggleGroup tg = new ToggleGroup();
        rbAuto.setToggleGroup(tg);
        rbManuel.setToggleGroup(tg);
        rbAuto.setSelected(true);

        // Listener mode
        rbManuel.selectedProperty().addListener((obs, oldVal, isManuel) -> {
            vitesseBox.setVisible(!isManuel);
            vitesseBox.setManaged(!isManuel);
            if (!isManuel) btnSuivant.setDisable(true);
        });

        dessinerCarte();
        mapCanvas.setOnMouseClicked(event -> {
            if (!modeCalibrage) return;
            double x = event.getX() / mapCanvas.getWidth();
            double y = event.getY() / mapCanvas.getHeight();
            System.out.printf("Point : (%.4f, %.4f) -> ville ?%n", x, y);
            // Pour mettre à jour la ville selectionnée (optionnel)
            String ville = cbDepart.getValue(); // ou une combo de sélection
            if (ville != null) {
                posCanvas.put(ville, new double[]{x, y});
                System.out.printf("Mise à jour de %s : {%.4f, %.4f}%n", ville, x, y);
                dessinerCarte();
            }
        });
    }

    private void chargerGraphe() {
        graphe = new Graphe();
        try {
            graphe.chargerPositions("data/villes_positions.csv");
            graphe.chargerAretes("data/distances.csv");
        } catch (Exception e) {
            System.err.println("[WARN] CSV non trouvé — graphe TP de base");
            graphe = Graphe.creerGrapheExtension();
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Boutons FXML
    // ─────────────────────────────────────────────────────────────────────

    @FXML
    public void onLancer() {
        String dep = cbDepart.getValue();
        String arr = cbArrivee.getValue();
        if (dep == null || arr == null || dep.equals(arr)) return;

        stopAuto();
        resetEtat();

        HeuristicProvider h = construireH(arr);

        // Algorithmes non-A* : résultat immédiat, pas d'animation
        String algo = cbAlgorithme.getValue();
        if (!algo.equals("A*")) {
            SearchResult r;
            if (algo.equals("UCS")) {
                r = new UCS(graphe).rechercher(dep, arr);
            } else if (algo.equals("Best-First")) {
                r = new BestFirstSearch(graphe, h).rechercher(dep, arr);
            } else {
                AStar a = new AStar(graphe, h);
                a.setTraceActive(false);
                r = a.rechercherBidirectionnel(dep, arr, construireH(dep));
            }
            cheminOptimal = r.getChemin();
            // Marquer tous les nœuds du chemin comme "explorés" pour affichage
            for (int i = 0; i < cheminOptimal.size(); i++)
                exploredOrder.put(cheminOptimal.get(i), i + 1);
            afficherResultat(r);
            dessinerCarte();
            return;
        }

        // ── A* avec animation ─────────────────────────────────────────────
        TraceCapture tc = new TraceCapture(graphe, h, dep, arr);
        frames      = tc.getFrames();
        finalResult = tc.getResult();
        frameIdx    = 0;
        enCours     = true;

        traceArea.appendText("━━━ " + dep + "  →  " + arr + " ━━━\n\n");
        lblIterCourante.setText("0 / " + frames.size());

        if (rbManuel.isSelected()) {
            btnSuivant.setDisable(false);
        } else {
            lancerAuto();
        }
    }

    /** Avance d'une seule étape (mode pas-à-pas) */
    @FXML
    public void onSuivant() {
        if (!enCours) return;
        if (frameIdx < frames.size()) {
            appliquerFrame(frames.get(frameIdx++));
        }
        if (frameIdx >= frames.size()) {
            terminer();
        }
    }

    @FXML
    public void onReset() {
        stopAuto();
        resetEtat();
        dessinerCarte();
    }
    @FXML
    public void toggleCalibrage() {
        modeCalibrage = !modeCalibrage;
        btnCalibrer.setText(modeCalibrage ? "✅ Quitter calibrage" : "📍 Calibrer");
        if (!modeCalibrage) {
            System.out.println("\n--- Copiez ceci dans la déclaration de posCanvas ---");
            for (var e : posCanvas.entrySet()) {
                System.out.printf("put(\"%s\", new double[]{%.4f, %.4f});%n",
                    e.getKey(), e.getValue()[0], e.getValue()[1]);
            }
            System.out.println("-------------------------------------------------\n");
        }
    }

    @FXML
    public void onClearConsole() {
        traceArea.clear();
        openListBox.getChildren().clear();
        closedListBox.getChildren().clear();
        lblIterCourante.setText("—");
        lblNoeudCourant.setText("—");
        lblOpenCount.setText("(0)");
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Animation automatique
    // ─────────────────────────────────────────────────────────────────────

    private void lancerAuto() {
        double ms = (sldVitesse != null) ? sldVitesse.getValue() : 800;
        autoTimeline = new Timeline(new KeyFrame(Duration.millis(ms), e -> {
            if (frameIdx < frames.size()) {
                appliquerFrame(frames.get(frameIdx++));
            } else {
                terminer();
            }
        }));
        autoTimeline.setCycleCount(Timeline.INDEFINITE);
        autoTimeline.play();
    }

    private void stopAuto() {
        if (autoTimeline != null) { autoTimeline.stop(); autoTimeline = null; }
    }

    private void terminer() {
        stopAuto();
        enCours = false;
        btnSuivant.setDisable(true);
        if (finalResult != null) {
            cheminOptimal = finalResult.getChemin();
            afficherResultat(finalResult);
        }
        dessinerCarte();
        traceArea.appendText("\n✔ Recherche terminée.\n");
        traceArea.setScrollTop(Double.MAX_VALUE);
    }

    /** Applique une frame : met à jour carte + console */
    private void appliquerFrame(StepFrame f) {

        // Numéroter ce nœud s'il n'est pas déjà dans closed
        if (!exploredOrder.containsKey(f.courant)) {
            exploredOrder.put(f.courant, exploredOrder.size() + 1);
        }

        // Bandeau
        lblIterCourante.setText(f.iteration + " / " + frames.size());
        lblNoeudCourant.setText(f.courant);

        // Open list
        rafraichirOpenList(f.openList, f.openListF, f.courant);

        // Closed list
        rafraichirClosedList();

        // Log
        traceArea.appendText(f.log + "\n");
        traceArea.setScrollTop(Double.MAX_VALUE);

        // Carte
        dessinerCarte();
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Rafraîchissement console droite
    // ─────────────────────────────────────────────────────────────────────

    private void rafraichirOpenList(List<String> open, Map<String, Double> fVals, String courant) {
        openListBox.getChildren().clear();
        lblOpenCount.setText("(" + open.size() + ")");
        for (int i = 0; i < open.size(); i++) {
            String v    = open.get(i);
            double fVal = fVals.getOrDefault(v, 0.0);
            boolean cur = v.equals(courant);
            Label lbl = new Label(String.format("%d.  %-12s  f=%.0f", i + 1, v, fVal));
            lbl.getStyleClass().add(cur ? "open-item-current" : "open-item");
            lbl.setMaxWidth(Double.MAX_VALUE);
            openListBox.getChildren().add(lbl);
        }
    }

    private void rafraichirClosedList() {
        closedListBox.getChildren().clear();
        for (Map.Entry<String, Integer> e : exploredOrder.entrySet()) {
            Label lbl = new Label(String.format("  %2d.  %s", e.getValue(), e.getKey()));
            lbl.getStyleClass().add("closed-item");
            lbl.setMaxWidth(Double.MAX_VALUE);
            closedListBox.getChildren().add(lbl);
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Dessin carte
    // ─────────────────────────────────────────────────────────────────────

    private void dessinerCarte() {
        GraphicsContext gc = mapCanvas.getGraphicsContext2D();
        double W = mapCanvas.getWidth();
        double H = mapCanvas.getHeight();
        gc.clearRect(0, 0, W, H);

        // 1 — Fond
        if (tunisieImage != null && !tunisieImage.isError()) {
            gc.drawImage(tunisieImage, 0, 0, W, H);
        } else {
            gc.setFill(Color.web("#1a2a3a")); gc.fillRect(0, 0, W, H);
        }

        String dep = cbDepart.getValue()  != null ? cbDepart.getValue()  : "";
        String arr = cbArrivee.getValue() != null ? cbArrivee.getValue() : "";

        // 2 — Arêtes normales
        gc.setLineDashes();
        for (String src : graphe.getVilles()) {
            double[] pS = posCanvas.get(src);
            if (pS == null) continue;
            for (Edge e : graphe.getVoisins(src)) {
                double[] pD = posCanvas.get(e.getDestination());
                if (pD == null) continue;
                boolean inPath = cheminOptimal.size() >= 2
                    && cheminOptimal.contains(src)
                    && cheminOptimal.contains(e.getDestination());
                if (inPath) continue;
                gc.setStroke(Color.web("#1e4080", 0.60));
                gc.setLineWidth(1.3);
                gc.strokeLine(pS[0]*W, pS[1]*H, pD[0]*W, pD[1]*H);
            }
        }

        // 3 — Chemin optimal
        if (cheminOptimal.size() >= 2) {
            for (int i = 0; i < cheminOptimal.size() - 1; i++) {
                double[] p1 = posCanvas.get(cheminOptimal.get(i));
                double[] p2 = posCanvas.get(cheminOptimal.get(i + 1));
                if (p1 == null || p2 == null) continue;
                // halo large
                gc.setStroke(Color.web("#00ff88", 0.12)); gc.setLineWidth(18);
                gc.strokeLine(p1[0]*W, p1[1]*H, p2[0]*W, p2[1]*H);
                // halo moyen
                gc.setStroke(Color.web("#00ff88", 0.35)); gc.setLineWidth(6);
                gc.strokeLine(p1[0]*W, p1[1]*H, p2[0]*W, p2[1]*H);
                // trait net
                gc.setStroke(Color.web("#00ff88", 1.0)); gc.setLineWidth(2.5);
                gc.strokeLine(p1[0]*W, p1[1]*H, p2[0]*W, p2[1]*H);
            }
        }

        // 4 — Halos nœuds explorés
        for (String v : exploredOrder.keySet()) {
            double[] p = posCanvas.get(v);
            if (p == null) continue;
            gc.setFill(Color.web("#ff8800", 0.10)); gc.fillOval(p[0]*W-18, p[1]*H-18, 36, 36);
            gc.setFill(Color.web("#ff8800", 0.24)); gc.fillOval(p[0]*W-10, p[1]*H-10, 20, 20);
        }

        // 5 — Nœuds + numéros + labels
        Font fontBold   = Font.font("Segoe UI", FontWeight.BOLD, 10);
        Font fontNormal = Font.font("Segoe UI", 9);
        Font fontNum    = Font.font("Segoe UI", FontWeight.BOLD, 9);

        for (Map.Entry<String, double[]> entry : posCanvas.entrySet()) {
            String   ville = entry.getKey();
            double[] p     = entry.getValue();
            double   cx    = p[0] * W;
            double   cy    = p[1] * H;

            boolean inPath  = cheminOptimal.contains(ville);
            boolean isDep   = ville.equals(dep);
            boolean isArr   = ville.equals(arr);
            boolean isExp   = exploredOrder.containsKey(ville);
            Integer numExp  = exploredOrder.get(ville);

            double r;
            Color  fill;
            if      (isDep)   { r = 8.5; fill = Color.web("#00c8ff"); }
            else if (isArr)   { r = 8.5; fill = Color.web("#ff3860"); }
            else if (inPath)  { r = 7.0; fill = Color.web("#00ff88"); }
            else if (isExp)   { r = 5.5; fill = Color.web("#ff9a30"); }
            else              { r = 4.0; fill = Color.web("#dde8f8", 0.85); }

            // Halos spéciaux
            if (isDep || isArr) {
                gc.setFill(isDep ? Color.web("#00c8ff",0.20) : Color.web("#ff3860",0.20));
                gc.fillOval(cx-r-7, cy-r-7, (r+7)*2, (r+7)*2);
                gc.setFill(isDep ? Color.web("#00c8ff",0.38) : Color.web("#ff3860",0.38));
                gc.fillOval(cx-r-3, cy-r-3, (r+3)*2, (r+3)*2);
            } else if (inPath) {
                gc.setFill(Color.web("#00ff88", 0.22));
                gc.fillOval(cx-r-3, cy-r-3, (r+3)*2, (r+3)*2);
            }

            // Contour blanc
            gc.setFill(Color.web("#ffffff", 0.90));
            gc.fillOval(cx-r-1.5, cy-r-1.5, (r+1.5)*2, (r+1.5)*2);

            // Point
            gc.setFill(fill);
            gc.fillOval(cx-r, cy-r, r*2, r*2);

            // Reflet
            if (r >= 6) {
                gc.setFill(Color.web("#ffffff", 0.28));
                gc.fillOval(cx-r*0.45, cy-r*0.72, r*0.55, r*0.40);
            }

            // Numéro d'exploration (badge doré)
            if (numExp != null) {
                String ns  = String.valueOf(numExp);
                double nbw = ns.length() * 6.2 + 4;
                double nbh = 12.0;
                double nx  = cx - r - nbw - 2;
                double ny  = cy - nbh / 2;
                gc.setFill(Color.web("#000000", 0.60));
                gc.fillRoundRect(nx-1, ny-1, nbw+2, nbh+2, 4, 4);
                gc.setFill(Color.web("#ffd700", 0.95));
                gc.fillRoundRect(nx, ny, nbw, nbh, 4, 4);
                gc.setFont(fontNum);
                gc.setFill(Color.web("#1a1000"));
                gc.fillText(ns, nx + 2, ny + nbh - 2.5);
            }

            // Label ville
            boolean imp = isDep || isArr || inPath;
            gc.setFont(imp ? fontBold : fontNormal);
            double offX = (p[0] > 0.78) ? -(ville.length() * 5.8 + r + 2) : r + 5;
            double lx = cx + offX;
            double ly = cy + 4;

            if (imp) {
                double tw = ville.length() * 6.2;
                gc.setFill(Color.web("#000000", 0.60));
                gc.fillRoundRect(lx-2, ly-10, tw+4, 13, 3, 3);
            }
            gc.setFill(Color.web("#000000", 0.82));
            gc.fillText(ville, lx+1, ly+1);
            gc.setFill(imp ? Color.WHITE : Color.web("#c8d8f0", 0.95));
            gc.fillText(ville, lx, ly);
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Utilitaires
    // ─────────────────────────────────────────────────────────────────────

    private void resetEtat() {
        cheminOptimal.clear();
        exploredOrder.clear();
        frames.clear();
        frameIdx    = 0;
        enCours     = false;
        finalResult = null;
        btnSuivant.setDisable(true);
        lblResultat.setText("—");
        lblCout.setText("—");
        lblNoeudsClosed.setText("—");
        lblIterCourante.setText("—");
        lblNoeudCourant.setText("—");
        lblOpenCount.setText("(0)");
        openListBox.getChildren().clear();
        closedListBox.getChildren().clear();
    }

    private HeuristicProvider construireH(String dest) {
        if ("Haversine (GPS)".equals(cbHeuristique.getValue()))
            return graphe.haversineProvider(dest);
        return v -> hTP.getOrDefault(v, 0.0);
    }

    private void afficherResultat(SearchResult r) {
        lblResultat.setText(r.cheminFormate());
        lblCout.setText(String.format("%.0f km", r.getCoutTotal()));
        lblNoeudsClosed.setText(String.valueOf(r.getNoeudsExplores()));
        traceArea.appendText(String.format(
            "━━━ Résultat %s ━━━\n  Chemin   : %s\n  Coût     : %.0f km\n  Explorés : %d nœuds\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n",
            r.getAlgorithme(), r.cheminFormate(), r.getCoutTotal(), r.getNoeudsExplores()
        ));
    }

    // ─────────────────────────────────────────────────────────────────────
    //  StepFrame — état complet d'une itération A*
    // ─────────────────────────────────────────────────────────────────────

    static class StepFrame {
        String              courant;
        int                 iteration;
        List<String>        openList;   // villes triées par f croissant
        Map<String, Double> openListF;  // f(n) par ville
        String              log;
    }

    // ─────────────────────────────────────────────────────────────────────
    //  TraceCapture — exécute A* et capture chaque itération
    // ─────────────────────────────────────────────────────────────────────

    private static class TraceCapture {

        private final List<StepFrame> frames = new ArrayList<>();
        private       SearchResult    result;

        TraceCapture(Graphe graphe, HeuristicProvider h, String depart, String arrivee) {

            Map<String, Node>   noeudsMap = new HashMap<>();
            PriorityQueue<Node> openPQ    = new PriorityQueue<>();
            Set<String>         closed    = new LinkedHashSet<>();

            // Helper : obtenir ou créer un Node
            java.util.function.Function<String, Node> getN = v -> {
                noeudsMap.putIfAbsent(v, new Node(v));
                return noeudsMap.get(v);
            };

            // Nœud de départ
            Node nd = getN.apply(depart);
            nd.setG(0);
            nd.setF(h.getH(depart));
            openPQ.add(nd);

            int iter = 0;

            while (!openPQ.isEmpty()) {

                Node cur = openPQ.poll();
                if (closed.contains(cur.getId())) continue;

                iter++;

                // ── Construire la frame ──────────────────────────────────
                StepFrame sf = new StepFrame();
                sf.courant   = cur.getId();
                sf.iteration = iter;

                // Open list dédupliquée et triée par f
                List<Node> copie = new ArrayList<>(openPQ);
                copie.sort(Comparator.comparingDouble(Node::getF));
                Map<String, Double> fMap  = new LinkedHashMap<>();
                List<String>        oList = new ArrayList<>();
                for (Node nd2 : copie) {
                    if (!fMap.containsKey(nd2.getId()) && !closed.contains(nd2.getId())) {
                        fMap.put(nd2.getId(), nd2.getF());
                        oList.add(nd2.getId());
                    }
                }
                sf.openList  = oList;
                sf.openListF = fMap;

                // Log texte
                StringBuilder sb = new StringBuilder();
                sb.append(String.format("── Itération %d ──────────────────\n", iter));
                sb.append(String.format("  Nœud   : %s\n", cur.getId()));
                sb.append(String.format("  g=%.0f  h=%.0f  f=%.0f\n",
                    cur.getG(), h.getH(cur.getId()), cur.getF()));
                sb.append("  Open   : [");
                int lim = Math.min(oList.size(), 4);
                for (int i = 0; i < lim; i++) {
                    String v = oList.get(i);
                    sb.append(v).append("(").append(String.format("%.0f", fMap.get(v))).append(")");
                    if (i < lim - 1) sb.append(", ");
                }
                if (oList.size() > 4) sb.append(", …");
                sb.append("]\n");
                sb.append("  Closed : ").append(closed.isEmpty() ? "∅" : closed.toString()).append("\n");
                sf.log = sb.toString();

                frames.add(sf);

                // ── Destination atteinte ? ───────────────────────────────
                if (cur.getId().equals(arrivee)) {
                    List<String> path = new ArrayList<>();
                    Node n = cur;
                    while (n != null) { path.add(0, n.getId()); n = n.getParent(); }
                    result = new SearchResult("A*", path, cur.getG(), closed.size() + 1);
                    break;
                }

                closed.add(cur.getId());

                // ── Expansion voisins ────────────────────────────────────
                for (Edge e : graphe.getVoisins(cur.getId())) {
                    if (closed.contains(e.getDestination())) continue;
                    double gNew = cur.getG() + e.getWeight();
                    Node voisin = getN.apply(e.getDestination());
                    if (gNew < voisin.getG()) {
                        voisin.setG(gNew);
                        voisin.setF(gNew + h.getH(e.getDestination()));
                        voisin.setParent(cur);
                        openPQ.add(voisin);
                    }
                }
            }

            if (result == null)
                result = new SearchResult("A*", Collections.emptyList(),
                                          Double.MAX_VALUE, closed.size());
        }

        List<StepFrame> getFrames() { return frames; }
        SearchResult    getResult() { return result; }
    }
}