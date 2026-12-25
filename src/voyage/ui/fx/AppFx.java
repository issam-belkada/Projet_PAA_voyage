package voyage.ui.fx;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import voyage.appli.Session;
import voyage.io.FormatFichierException;
import voyage.modele.Chambre;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Interface graphique JavaFX organisée s'appuyant sur {@link Session},
 * avec l'apparence par défaut de JavaFX.
 */
public class AppFx extends Application {

    private static final String DOSSIER_SAUVEGARDE_DEFAUT = "sorties";

    private Session session;
    private String cheminFichierCourant;
    private Integer coutInitial;

    private final Label kpiFichierValeur = new Label("—");
    private final Label kpiEffectifValeur = new Label("—");
    private final Label kpiCoutInitialValeur = new Label("—");
    private final Label kpiCoutValeur = new Label("—");
    private final Label statutLabel = new Label("Chargez un fichier de groupe pour commencer.");

    private final Button btnCharger = new Button("Charger un fichier");
    private final Button btnResoudre = new Button("Résoudre");
    private final Button btnSauvegarder = new Button("Sauvegarder");
    private final CheckBox chkSeulementJaloux = new CheckBox("Afficher uniquement les jaloux");

    private final ObservableList<LigneAffectation> lignesTable = FXCollections.observableArrayList();
    private final TableView<LigneAffectation> tableAffectations = new TableView<>(lignesTable);

    private final TextArea zoneResume = new TextArea();
    private final TextArea zoneBrute = new TextArea();

    public record LigneAffectation(String personne, String chambre, String statut) {}

    @Override
    public void start(Stage stage) {
        BorderPane racine = new BorderPane();
        racine.setPadding(new Insets(14));

        racine.setTop(construireEnTete(stage));
        racine.setCenter(construireCentre());
        racine.setBottom(construirePied());

        configurerTable();
        configurerZonesTexte();
        etatInitialBoutons();

        Scene scene = new Scene(racine, 820, 560);
        stage.setTitle("Voyage — Organisation des chambres");
        stage.setScene(scene);
        stage.show();
    }

    private VBox construireEnTete(Stage stage) {
        Label titre = new Label("Organisation des chambres");
        titre.setFont(Font.font(null, FontWeight.BOLD, 19));

        Label sousTitre = new Label("Minimisation des personnes jalouses");

        VBox titres = new VBox(2, titre, sousTitre);

        btnCharger.setOnAction(e -> choisirFichier(stage));
        btnResoudre.setOnAction(e -> actionResoudre());
        btnSauvegarder.setOnAction(e -> actionSauvegarder(stage));

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        HBox barreBoutons = new HBox(8, titres, espace, btnCharger, btnResoudre, btnSauvegarder);
        barreBoutons.setAlignment(Pos.CENTER_LEFT);

        HBox barreKpi = new HBox(10,
                creerCarteKpi("Fichier", kpiFichierValeur),
                creerCarteKpi("Effectif", kpiEffectifValeur),
                creerCarteKpi("Coût initial", kpiCoutInitialValeur),
                creerCarteKpi("Coût actuel", kpiCoutValeur));
        barreKpi.setPadding(new Insets(8, 0, 8, 0));

        return new VBox(6, barreBoutons, barreKpi, new Separator());
    }

    private VBox creerCarteKpi(String titre, Label valeur) {
        Label lblTitre = new Label(titre);
        lblTitre.setFont(Font.font(11));

        valeur.setFont(Font.font(null, FontWeight.BOLD, 14));

        VBox carte = new VBox(2, lblTitre, valeur);
        carte.setPadding(new Insets(8, 12, 8, 12));
        carte.setStyle("-fx-border-color: -fx-box-border; -fx-border-radius: 4;");
        HBox.setHgrow(carte, Priority.ALWAYS);
        carte.setMaxWidth(Double.MAX_VALUE);
        return carte;
    }

    private TabPane construireCentre() {
        chkSeulementJaloux.setOnAction(e -> rafraichirTable());

        HBox barreFiltre = new HBox(10, chkSeulementJaloux);
        barreFiltre.setAlignment(Pos.CENTER_LEFT);
        barreFiltre.setPadding(new Insets(0, 0, 6, 0));

        VBox ongletTable = new VBox(6, barreFiltre, tableAffectations);
        ongletTable.setPadding(new Insets(10));
        VBox.setVgrow(tableAffectations, Priority.ALWAYS);

        Tab tabAffectations = new Tab("Affectations", ongletTable);
        tabAffectations.setClosable(false);

        VBox ongletResume = new VBox(zoneResume);
        ongletResume.setPadding(new Insets(10));
        VBox.setVgrow(zoneResume, Priority.ALWAYS);
        Tab tabResume = new Tab("Synthèse & jaloux", ongletResume);
        tabResume.setClosable(false);

        VBox ongletBrut = new VBox(zoneBrute);
        ongletBrut.setPadding(new Insets(10));
        VBox.setVgrow(zoneBrute, Priority.ALWAYS);
        Tab tabBrut = new Tab("Aperçu texte", ongletBrut);
        tabBrut.setClosable(false);

        return new TabPane(tabAffectations, tabResume, tabBrut);
    }

    private HBox construirePied() {
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Label credits = new Label("Réalisé par Issam Belkada et Walid Ahmed Khodja");
        credits.setFont(Font.font(11));

        HBox bas = new HBox(12, statutLabel, espace, credits);
        bas.setAlignment(Pos.CENTER_LEFT);
        bas.setPadding(new Insets(8, 0, 0, 0));
        return bas;
    }

    private void configurerTable() {
        tableAffectations.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableAffectations.setPlaceholder(new Label("Aucune affectation chargée."));

        TableColumn<LigneAffectation, String> colPersonne = new TableColumn<>("Personne");
        colPersonne.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().personne()));

        TableColumn<LigneAffectation, String> colChambre = new TableColumn<>("Chambre");
        colChambre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().chambre()));

        TableColumn<LigneAffectation, String> colStatut = new TableColumn<>("Statut");
        colStatut.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().statut()));

        tableAffectations.getColumns().addAll(List.of(colPersonne, colChambre, colStatut));
    }

    private void configurerZonesTexte() {
        zoneResume.setEditable(false);
        zoneResume.setWrapText(true);
        zoneResume.setFont(Font.font("Monospace", 13));

        zoneBrute.setEditable(false);
        zoneBrute.setFont(Font.font("Monospace", 13));
    }

    private void etatInitialBoutons() {
        btnResoudre.setDisable(true);
        btnSauvegarder.setDisable(true);
        chkSeulementJaloux.setDisable(true);
    }

    private void choisirFichier(Stage stage) {
        FileChooser selecteur = new FileChooser();
        selecteur.setTitle("Choisir un fichier de groupe");
        selecteur.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichiers texte (*.txt)", "*.txt"));

        Path courant = Path.of(".").toAbsolutePath().normalize();
        if (Files.isDirectory(courant)) {
            selecteur.setInitialDirectory(courant.toFile());
        }

        File fichier = selecteur.showOpenDialog(stage);
        if (fichier == null) {
            return;
        }
        try {
            session = Session.depuisFichier(fichier.getAbsolutePath());
            cheminFichierCourant = fichier.getAbsolutePath();
            coutInitial = session.getCout();

            btnResoudre.setDisable(false);
            btnSauvegarder.setDisable(false);
            chkSeulementJaloux.setDisable(false);

            rafraichirTout("Groupe chargé : " + fichier.getName());
        } catch (FileNotFoundException e) {
            afficherErreur("Fichier introuvable : " + fichier.getAbsolutePath());
        } catch (FormatFichierException e) {
            afficherErreur("Fichier invalide : " + e.getMessage());
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void actionResoudre() {
        if (session == null) {
            return;
        }
        try {
            session.resoudre();
            rafraichirTout("Résolution terminée.");
        } catch (IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void actionSauvegarder(Stage stage) {
        if (session == null) {
            return;
        }
        FileChooser selecteur = new FileChooser();
        selecteur.setTitle("Sauvegarder la solution");
        selecteur.setInitialFileName("solution.txt");
        selecteur.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichiers texte (*.txt)", "*.txt"));

        Path dossierSorties = Path.of(DOSSIER_SAUVEGARDE_DEFAUT);
        try {
            Files.createDirectories(dossierSorties);
            selecteur.setInitialDirectory(dossierSorties.toFile());
        } catch (IOException ignored) {
            // Garde le dossier par défaut du sélecteur si la création échoue.
        }

        File cible = selecteur.showSaveDialog(stage);
        if (cible == null) {
            return;
        }

        Path cheminCible = cible.toPath().toAbsolutePath().normalize();
        if (cheminFichierCourant != null) {
            Path origine = Path.of(cheminFichierCourant).toAbsolutePath().normalize();
            if (origine.equals(cheminCible)) {
                afficherErreur("Le fichier de sauvegarde doit être différent du fichier du groupe.");
                return;
            }
        }

        try {
            session.sauvegarder(cheminCible.toString());
            Path base = Path.of(".").toAbsolutePath().normalize();
            String aff = cheminCible.startsWith(base)
                    ? base.relativize(cheminCible).toString()
                    : cheminCible.toString();
            statutLabel.setText("Sauvegardé dans : " + aff);
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void rafraichirTout(String messageStatut) {
        Groupe groupe = session.getGroupe();
        String nomFichier = cheminFichierCourant != null
                ? Path.of(cheminFichierCourant).getFileName().toString()
                : "—";
        int coutActuel = session.getCout();

        kpiFichierValeur.setText(nomFichier);
        kpiEffectifValeur.setText(groupe.getNbPersonnes() + " pers. / " + groupe.getNbChambres() + " ch.");
        kpiCoutInitialValeur.setText(coutInitial != null ? String.valueOf(coutInitial) : "—");
        kpiCoutValeur.setText(String.valueOf(coutActuel));

        rafraichirTable();

        List<Personne> jaloux = session.getJaloux();
        String nomsJaloux = jaloux.stream().map(Personne::getNom).collect(Collectors.joining(", "));
        StringBuilder resume = new StringBuilder();
        resume.append("Fichier source : ").append(cheminFichierCourant).append('\n');
        resume.append("Effectif       : ").append(groupe.getNbPersonnes()).append(" personnes, ")
                .append(groupe.getNbChambres()).append(" chambres\n");
        resume.append("Coût initial   : ").append(coutInitial != null ? coutInitial : "—").append('\n');
        resume.append("Coût actuel    : ").append(coutActuel).append('\n');
        resume.append("Jaloux (").append(jaloux.size()).append(")   : ")
                .append(nomsJaloux.isEmpty() ? "aucun" : nomsJaloux).append('\n');
        zoneResume.setText(resume.toString());

        zoneBrute.setText(session.getAffectation().toString().replace(", ", "\n"));
        statutLabel.setText(messageStatut);
    }

    private void rafraichirTable() {
        if (session == null) {
            lignesTable.clear();
            return;
        }
        Groupe groupe = session.getGroupe();
        Set<Personne> jalouxSet = new HashSet<>(session.getJaloux());
        boolean seulementJaloux = chkSeulementJaloux.isSelected();

        List<LigneAffectation> nouvelles = new ArrayList<>();
        for (Personne p : groupe.getPersonnes()) {
            boolean estJaloux = jalouxSet.contains(p);
            if (seulementJaloux && !estJaloux) {
                continue;
            }
            Chambre c = session.getAffectation().getChambre(p);
            String nomChambre = (c != null) ? c.getNom() : "—";
            nouvelles.add(new LigneAffectation(p.getNom(), nomChambre, estJaloux ? "Jaloux" : "OK"));
        }
        lignesTable.setAll(nouvelles);
    }

    private void afficherErreur(String message) {
        Alert alerte = new Alert(Alert.AlertType.ERROR);
        alerte.setTitle("Erreur");
        alerte.setHeaderText(null);
        alerte.setContentText(message);
        alerte.showAndWait();
    }
}