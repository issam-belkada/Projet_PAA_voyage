package voyage.ui.fx;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.stream.Collectors;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import voyage.appli.Session;
import voyage.io.FormatFichierException;

/**
 * Interface graphique JavaFX minimale s'appuyant sur {@link Session}.
 */
public class AppFx extends Application {

    private Session session;
    private String cheminFichierCourant;

    private final Label statutLabel = new Label("Aucun groupe chargé.");
    private final TextArea zoneAffichage = new TextArea();
    private final Button btnResoudre = new Button("Résoudre");
    private final Button btnSauvegarder = new Button("Sauvegarder");

    @Override
    public void start(Stage stage) {
        zoneAffichage.setEditable(false);
        zoneAffichage.setPrefRowCount(14);

        btnResoudre.setDisable(true);
        btnSauvegarder.setDisable(true);

        Button btnCharger = new Button("Charger un fichier");
        btnCharger.setOnAction(e -> choisirFichier(stage));
        btnResoudre.setOnAction(e -> actionResoudre());
        btnSauvegarder.setOnAction(e -> actionSauvegarder(stage));

        HBox barreActions = new HBox(10, btnCharger, btnResoudre, btnSauvegarder);
        VBox racine = new VBox(12, barreActions, statutLabel, zoneAffichage);
        racine.setPadding(new Insets(14));

        stage.setTitle("Voyage — Organisation des chambres (JavaFX)");
        stage.setScene(new Scene(racine, 560, 380));
        stage.show();
    }

    private void choisirFichier(Stage stage) {
        FileChooser selecteur = new FileChooser();
        selecteur.setTitle("Choisir un fichier de groupe");
        File fichier = selecteur.showOpenDialog(stage);
        if (fichier == null) {
            return;
        }
        try {
            session = Session.depuisFichier(fichier.getAbsolutePath());
            cheminFichierCourant = fichier.getAbsolutePath();
            btnResoudre.setDisable(false);
            btnSauvegarder.setDisable(false);
            rafraichirAffichage("Groupe chargé : " + fichier.getName());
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
            int avant = session.getCout();
            session.resoudre();
            rafraichirAffichage("Meilleure solution trouvée (coût avant : " + avant + ").");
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
        File cible = selecteur.showSaveDialog(stage);
        if (cible == null) {
            return;
        }
        try {
            session.sauvegarder(cible.getAbsolutePath());
            statutLabel.setText("Sauvegardé dans : " + cible.getName());
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void rafraichirAffichage(String messageStatut) {
        String jaloux = session.getJaloux().stream()
                .map(p -> p.getNom())
                .collect(Collectors.joining(", "));
        statutLabel.setText(messageStatut + " | Coût : " + session.getCout()
                + (jaloux.isEmpty() ? "" : " | Jaloux : " + jaloux));
        zoneAffichage.setText(session.getAffectation().toString().replace(", ", "\n"));
    }

    private void afficherErreur(String message) {
        Alert alerte = new Alert(Alert.AlertType.ERROR);
        alerte.setTitle("Erreur");
        alerte.setHeaderText(null);
        alerte.setContentText(message);
        alerte.showAndWait();
    }
}