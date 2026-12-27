package voyage.ui.fx;

import java.util.Optional;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import voyage.appli.ConstructeurGroupe;
import voyage.appli.ConstructeurGroupe.Relation;
import voyage.modele.Groupe;

/**
 * Fenêtre qui permet de construire un groupe à la main : personnes, chambres, relations et
 * préférences. Le contenu est gardé quand la fenêtre est fermée, pour pouvoir le compléter ensuite.
 */
public class FenetreCreation {

    /** Brouillon du groupe en cours de saisie. */
    private final ConstructeurGroupe brouillon = new ConstructeurGroupe();

    /** Fenêtre affichée au-dessus de la fenêtre principale. */
    private final Stage fenetre = new Stage();

    /** Liste des personnes. */
    private final ListView<String> listePersonnes = new ListView<>();

    /** Liste des chambres. */
    private final ListView<String> listeChambres = new ListView<>();

    /** Liste des relations « ne s'aiment pas ». */
    private final ListView<Relation> listeRelations = new ListView<>();

    /** Classement des chambres de la personne choisie, la préférée en premier. */
    private final ListView<String> listePreferences = new ListView<>();

    /** Première personne de la relation à ajouter. */
    private final ComboBox<String> choixPersonneA = new ComboBox<>();

    /** Seconde personne de la relation à ajouter. */
    private final ComboBox<String> choixPersonneB = new ComboBox<>();

    /** Personne dont on modifie les préférences. */
    private final ComboBox<String> choixPreferences = new ComboBox<>();

    /** Chambre à ajouter au classement, parmi celles qui restent à classer. */
    private final ComboBox<String> choixChambre = new ComboBox<>();

    /** Message d'aide ou d'erreur affiché en bas. */
    private final Label message = new Label();

    /** Groupe validé, ou {@code null} si la fenêtre a été fermée sans valider. */
    private Groupe resultat;

    /**
     * Prépare la fenêtre, sans l'afficher.
     *
     * @param parent la fenêtre principale
     */
    public FenetreCreation(Stage parent) {
        BorderPane racine = new BorderPane();
        racine.setPadding(new Insets(14));
        racine.setCenter(construireGrille());
        racine.setBottom(construirePied());

        fenetre.initOwner(parent);
        fenetre.initModality(Modality.WINDOW_MODAL);
        fenetre.setTitle("Créer un groupe");
        fenetre.setScene(new Scene(racine, 760, 600));
    }

    /**
     * Affiche la fenêtre et attend sa fermeture.
     *
     * @return le groupe créé, ou vide si l'utilisateur a annulé
     */
    public Optional<Groupe> demanderGroupe() {
        resultat = null;
        actualiser();
        fenetre.showAndWait();
        return Optional.ofNullable(resultat);
    }

    /**
     * Construit les quatre parties de la fenêtre.
     *
     * @return la grille qui les contient
     */
    private GridPane construireGrille() {
        GridPane grille = new GridPane();
        grille.setHgap(16);
        grille.setVgap(14);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints colonne = new ColumnConstraints();
            colonne.setPercentWidth(50);
            grille.getColumnConstraints().add(colonne);
            RowConstraints ligne = new RowConstraints();
            ligne.setPercentHeight(50);
            grille.getRowConstraints().add(ligne);
        }
        grille.add(construireListeNoms("1. Personnes", "Nom de la personne", listePersonnes,
                brouillon::ajouterPersonne, brouillon::supprimerPersonne), 0, 0);
        grille.add(construireListeNoms("2. Chambres", "Nom de la chambre", listeChambres,
                brouillon::ajouterChambre, brouillon::supprimerChambre), 1, 0);
        grille.add(construireRelations(), 0, 1);
        grille.add(construirePreferences(), 1, 1);
        return grille;
    }

    /**
     * Construit une liste de noms avec un champ d'ajout et un bouton de suppression.
     *
     * @param titre le titre de la partie
     * @param aide le texte affiché dans le champ vide
     * @param liste la liste à afficher
     * @param ajout l'action qui ajoute un nom au brouillon
     * @param suppression l'action qui retire un nom du brouillon
     * @return la partie construite
     */
    private VBox construireListeNoms(String titre, String aide, ListView<String> liste,
                                     Consumer<String> ajout, Consumer<String> suppression) {
        TextField champ = new TextField();
        champ.setPromptText(aide);
        HBox.setHgrow(champ, Priority.ALWAYS);

        Runnable ajouter = () -> executer(() -> {
            ajout.accept(champ.getText());
            champ.clear();
        });
        champ.setOnAction(e -> ajouter.run());
        Button btnAjouter = creerBouton("Ajouter", () -> {
            ajouter.run();
            champ.requestFocus();
        });
        return construirePartie(titre, new HBox(6, champ, btnAjouter), liste,
                creerBoutonSupprimer(liste, suppression));
    }

    /**
     * Construit la partie des relations « ne s'aiment pas ».
     *
     * @return la partie construite
     */
    private VBox construireRelations() {
        choixPersonneA.setPromptText("Personne");
        choixPersonneB.setPromptText("Personne");
        elargir(choixPersonneA);
        elargir(choixPersonneB);
        Button btnAjouter = creerBouton("Ajouter", () -> executer(() -> {
            brouillon.ajouterRelation(choixPersonneA.getValue(), choixPersonneB.getValue());
            choixPersonneB.setValue(null);
        }));
        HBox saisie = new HBox(6, choixPersonneA, new Label("et"), choixPersonneB, btnAjouter);
        saisie.setAlignment(Pos.CENTER_LEFT);
        return construirePartie("3. Qui ne s'aime pas ?", saisie, listeRelations,
                creerBoutonSupprimer(listeRelations, brouillon::supprimerRelation));
    }

    /**
     * Construit la partie des préférences : les chambres sont ajoutées une par une au classement.
     *
     * @return la partie construite
     */
    private VBox construirePreferences() {
        choixPreferences.setPromptText("Personne");
        choixChambre.setPromptText("Chambre");
        elargir(choixPreferences);
        elargir(choixChambre);
        choixPreferences.setOnAction(e -> actualiserPreferences());

        Button btnAjouter = creerBouton("Ajouter", () -> executer(
                () -> brouillon.ajouterPreference(choixPreferences.getValue(), choixChambre.getValue())));
        Button btnSupprimer = creerBoutonSupprimer(listePreferences,
                chambre -> brouillon.supprimerPreference(choixPreferences.getValue(), chambre));
        Button btnMonter = creerBouton("Monter", () -> deplacer(-1));
        Button btnDescendre = creerBouton("Descendre", () -> deplacer(1));
        btnMonter.disableProperty().bind(listePreferences.getSelectionModel().selectedItemProperty().isNull());
        btnDescendre.disableProperty().bind(listePreferences.getSelectionModel().selectedItemProperty().isNull());
        return construirePartie("4. Préférences (la préférée en haut)",
                new HBox(6, choixPreferences, choixChambre, btnAjouter),
                listePreferences, new HBox(6, btnSupprimer, btnMonter, btnDescendre));
    }

    /**
     * Construit le bas de la fenêtre : message et boutons.
     *
     * @return le pied de la fenêtre
     */
    private HBox construirePied() {
        message.setWrapText(true);
        message.setMinHeight(Region.USE_PREF_SIZE);
        message.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(message, Priority.ALWAYS);

        Button btnEffacer = creerBouton("Tout effacer", () -> executer(brouillon::vider));
        Button btnAnnuler = creerBouton("Annuler", fenetre::close);
        btnAnnuler.setCancelButton(true);
        Button btnValider = creerBouton("Valider le groupe", this::valider);

        HBox pied = new HBox(8, message, btnEffacer, btnAnnuler, btnValider);
        pied.setAlignment(Pos.CENTER_LEFT);
        pied.setPadding(new Insets(12, 0, 0, 0));
        return pied;
    }

    /**
     * Assemble une partie : titre, saisie, liste et boutons.
     *
     * @param titre le titre de la partie
     * @param saisie la ligne de saisie
     * @param liste la liste, qui occupe la place restante
     * @param boutons les boutons placés sous la liste
     * @return la partie construite
     */
    private static VBox construirePartie(String titre, Node saisie, ListView<?> liste, Node boutons) {
        Label etiquette = new Label(titre);
        etiquette.setFont(Font.font(null, FontWeight.BOLD, 13));
        liste.setPlaceholder(new Label("Vide"));
        liste.setMinHeight(60);
        VBox.setVgrow(liste, Priority.ALWAYS);
        return new VBox(6, etiquette, saisie, liste, boutons);
    }

    /**
     * Crée un bouton qui retire l'élément sélectionné d'une liste.
     *
     * @param <T> le type des éléments
     * @param liste la liste concernée
     * @param suppression l'action qui retire l'élément du brouillon
     * @return le bouton, actif seulement si un élément est sélectionné
     */
    private <T> Button creerBoutonSupprimer(ListView<T> liste, Consumer<T> suppression) {
        Button bouton = creerBouton("Supprimer",
                () -> executer(() -> suppression.accept(liste.getSelectionModel().getSelectedItem())));
        bouton.disableProperty().bind(liste.getSelectionModel().selectedItemProperty().isNull());
        return bouton;
    }

    /**
     * Crée un bouton dont le texte n'est jamais coupé.
     *
     * @param texte le texte du bouton
     * @param action l'action à exécuter
     * @return le bouton
     */
    private static Button creerBouton(String texte, Runnable action) {
        Button bouton = new Button(texte);
        bouton.setMinWidth(Region.USE_PREF_SIZE);
        bouton.setOnAction(e -> action.run());
        return bouton;
    }

    /**
     * Laisse une liste de choix occuper toute la largeur disponible.
     *
     * @param choix la liste de choix
     */
    private static void elargir(ComboBox<String> choix) {
        choix.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(choix, Priority.ALWAYS);
    }

    /**
     * Exécute une modification du brouillon, puis met la fenêtre à jour ou affiche l'erreur.
     *
     * @param modification la modification à faire
     */
    private void executer(Runnable modification) {
        try {
            modification.run();
            actualiser();
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    /**
     * Déplace la chambre sélectionnée dans le classement affiché.
     *
     * @param decalage -1 pour monter, 1 pour descendre
     */
    private void deplacer(int decalage) {
        int position = brouillon.deplacerChambre(choixPreferences.getValue(),
                listePreferences.getSelectionModel().getSelectedIndex(), decalage);
        actualiserPreferences();
        listePreferences.getSelectionModel().select(position);
        listePreferences.scrollTo(position);
    }

    /** Crée le groupe et ferme la fenêtre, ou explique ce qui manque. */
    private void valider() {
        try {
            resultat = brouillon.construire();
            fenetre.close();
        } catch (IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    /** Remet les listes et les choix en accord avec le brouillon. */
    private void actualiser() {
        listePersonnes.getItems().setAll(brouillon.getPersonnes());
        listeChambres.getItems().setAll(brouillon.getChambres());
        listeRelations.getItems().setAll(brouillon.getRelations());
        actualiserChoix(choixPersonneA);
        actualiserChoix(choixPersonneB);
        actualiserChoix(choixPreferences);
        actualiserPreferences();
        message.setStyle("");
        message.setText(decrireAvancement());
    }

    /**
     * Résume la saisie et ce qu'il reste à faire.
     *
     * @return le texte à afficher en bas de la fenêtre
     */
    private String decrireAvancement() {
        int nbPersonnes = brouillon.getPersonnes().size();
        int nbChambres = brouillon.getChambres().size();
        String effectif = nbPersonnes + " personne(s) et " + nbChambres + " chambre(s). ";
        if (nbPersonnes == 0 || nbPersonnes != nbChambres) {
            return effectif + "Il en faut le même nombre.";
        }
        int nbACompleter = brouillon.getPersonnesACompleter().size();
        return nbACompleter == 0
                ? effectif + "Le groupe est complet."
                : effectif + "Préférences à compléter pour " + nbACompleter + " personne(s).";
    }

    /**
     * Met à jour les personnes proposées, en gardant celle qui est choisie si elle existe encore.
     *
     * @param choix la liste de choix à mettre à jour
     */
    private void actualiserChoix(ComboBox<String> choix) {
        String valeur = choix.getValue();
        choix.getItems().setAll(brouillon.getPersonnes());
        choix.setValue(choix.getItems().contains(valeur) ? valeur : null);
    }

    /** Affiche le classement de la personne choisie et les chambres qu'il lui reste à classer. */
    private void actualiserPreferences() {
        String personne = choixPreferences.getValue();
        if (personne == null || !brouillon.getPersonnes().contains(personne)) {
            listePreferences.getItems().clear();
            choixChambre.getItems().clear();
            choixChambre.setValue(null);
            return;
        }
        String selection = listePreferences.getSelectionModel().getSelectedItem();
        listePreferences.getItems().setAll(brouillon.getPreferences(personne));
        choixChambre.getItems().setAll(brouillon.getChambresAClasser(personne));
        choixChambre.setValue(null);
        listePreferences.getSelectionModel().clearSelection();
        if (listePreferences.getItems().contains(selection)) {
            listePreferences.getSelectionModel().select(selection);
        }
    }

    /**
     * Affiche une erreur en bas de la fenêtre.
     *
     * @param texte l'explication destinée à l'utilisateur
     */
    private void afficherErreur(String texte) {
        message.setStyle("-fx-text-fill: #b00020;");
        message.setText(texte);
    }
}