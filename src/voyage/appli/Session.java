package voyage.appli;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import voyage.algo.Solveur;
import voyage.algo.SolveurAmeliore;
import voyage.io.FormatFichierException;
import voyage.io.LecteurGroupe;
import voyage.io.SauvegardeSolution;
import voyage.modele.Affectation;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Représente l'état courant d'une session de résolution : un groupe,
 * l'affectation active, le solveur et le chemin du fichier d'origine.
 */
public class Session {

    /** Graine du générateur aléatoire : une valeur fixe rend les résultats reproductibles. */
    private static final long GRAINE_PAR_DEFAUT = 42L;

    /** Groupe à organiser. */
    private final Groupe groupe;

    /** Solution actuelle, ou {@code null} tant qu'elle n'est pas initialisée. */
    private Affectation affectationCourante;

    /** Algorithme utilisé par la résolution automatique. */
    private final Solveur solveur;

    /** Chemin du fichier du groupe, ou {@code null} en mode manuel. */
    private final String cheminGroupe;

    /**
     * Crée une session à partir d'un groupe déjà construit (mode manuel ou tests).
     *
     * @param groupe       groupe configuré
     * @param solveur      solveur utilisé pour l'optimisation
     * @param cheminGroupe chemin du fichier source, ou {@code null} en mode manuel
     */
    public Session(Groupe groupe, Solveur solveur, String cheminGroupe) {
        this.groupe = Objects.requireNonNull(groupe, "Le groupe ne peut pas être nul.");
        this.solveur = Objects.requireNonNull(solveur, "Le solveur ne peut pas être nul.");
        this.cheminGroupe = cheminGroupe;
        if (groupe.getNbPersonnes() > 0 && groupe.getNbChambres() > 0
                && groupe.verifierPreferences().isEmpty()) {
            this.affectationCourante = groupe.affectationNaive();
        }
    }

    /**
     * Charge une session depuis un fichier texte de groupe.
     *
     * @param chemin chemin du fichier d'entrée
     * @return session initialisée avec l'affectation naïve
     * @throws IOException            en cas d'erreur d'accès ou de lecture
     * @throws FormatFichierException si le format du fichier est invalide
     */
    public static Session depuisFichier(String chemin) throws IOException, FormatFichierException {
        LecteurGroupe lecteur = new LecteurGroupe();
        Groupe groupe = lecteur.lire(chemin);
        return new Session(groupe, creerSolveur(groupe), chemin);
    }

    /**
     * Crée une session pour un groupe construit à la main, sans fichier.
     *
     * @param groupe le groupe, avec toutes ses préférences
     * @return session initialisée avec l'affectation naïve
     * @throws IllegalStateException s'il n'y a pas autant de personnes que de chambres
     */
    public static Session depuisGroupe(Groupe groupe) {
        return new Session(groupe, creerSolveur(groupe), null);
    }

    /**
     * Crée le solveur amélioré, réglé selon la taille du groupe.
     *
     * @param groupe le groupe à résoudre
     * @return le solveur
     */
    private static Solveur creerSolveur(Groupe groupe) {
        int n = Math.max(1, groupe.getNbPersonnes());
        int nbEssais = calculerNbEssais(n);
        long budgetNoeuds = calculerBudgetNoeuds(n);
        return new SolveurAmeliore(nbEssais, budgetNoeuds, new Random(GRAINE_PAR_DEFAUT));
    }

    /**
     * Choisit le nombre de descentes du solveur : moins il y a de personnes, plus on fait d'essais.
     *
     * @param n le nombre de personnes
     * @return le nombre de descentes à effectuer
     */
    private static int calculerNbEssais(int n) {
        if (n <= 25) {
            return 20;
        }
        if (n <= 60) {
            return 8;
        }
        return 3;
    }

    /**
     * Choisit le budget de la recherche exacte, qui diminue quand le groupe grandit.
     *
     * @param n le nombre de personnes (au moins 1)
     * @return le nombre maximal de nœuds à explorer
     */
    private static long calculerBudgetNoeuds(int n) {
        long denom = (long) n * (long) n;
        return Math.max(50_000L, 2_000_000_000L / denom);
    }

    /**
     * Initialise l'affectation naïve une fois la configuration manuelle terminée.
     */
    public void initialiserAffectationNaive() {
        this.affectationCourante = groupe.affectationNaive();
    }

    /**
     * Donne le groupe de la session.
     *
     * @return le groupe
     */
    public Groupe getGroupe() {
        return groupe;
    }

    /**
     * Donne la solution actuelle.
     *
     * @return l'affectation courante, ou {@code null} si elle n'est pas encore initialisée
     */
    public Affectation getAffectation() {
        return affectationCourante;
    }

    /**
     * Calcule le coût de la solution actuelle.
     *
     * @return le nombre de personnes jalouses
     * @throws IllegalStateException si aucune affectation n'est initialisée
     */
    public int getCout() {
        verifierAffectationPrete();
        return groupe.cout(affectationCourante);
    }

    /**
     * Cherche les personnes jalouses dans la solution actuelle.
     *
     * @return les personnes jalouses, dans l'ordre du groupe
     * @throws IllegalStateException si aucune affectation n'est initialisée
     */
    public List<Personne> getJaloux() {
        verifierAffectationPrete();
        return groupe.personnesJalouses(affectationCourante);
    }

    /**
     * Échange les chambres de deux personnes identifiées par leur nom.
     *
     * @param nomA nom de la première personne
     * @param nomB nom de la seconde personne
     */
    public void echanger(String nomA, String nomB) {
        verifierAffectationPrete();
        Personne a = groupe.getPersonne(nomA);
        Personne b = groupe.getPersonne(nomB);
        if (a == null) {
            throw new IllegalArgumentException("Personne inconnue : " + nomA);
        }
        if (b == null) {
            throw new IllegalArgumentException("Personne inconnue : " + nomB);
        }
        affectationCourante.echanger(a, b);
    }

    /**
     * Lance le solveur et remplace l'affectation courante.
     */
    public void resoudre() {
        this.affectationCourante = solveur.resoudre(groupe);
    }

    /**
     * Sauvegarde l'affectation courante dans un fichier distinct du fichier d'entrée.
     *
     * @param cheminFichierSortie chemin cible
     * @throws IOException en cas d'erreur d'écriture ou de chemin interdit
     */
    public void sauvegarder(String cheminFichierSortie) throws IOException {
        verifierAffectationPrete();
        if (cheminFichierSortie == null || cheminFichierSortie.isBlank()) {
            throw new IllegalArgumentException("Le nom du fichier de sauvegarde est obligatoire.");
        }
        if (cheminGroupe != null) {
            Path origine = Path.of(cheminGroupe).toAbsolutePath().normalize();
            Path cible = Path.of(cheminFichierSortie).toAbsolutePath().normalize();
            if (origine.equals(cible)) {
                throw new IOException("Impossible d'écraser le fichier du groupe d'origine.");
            }
        }
        SauvegardeSolution sauvegarde = new SauvegardeSolution();
        sauvegarde.sauvegarder(groupe, affectationCourante, cheminFichierSortie);
    }

    /**
     * Vérifie qu'une affectation existe.
     *
     * @throws IllegalStateException si aucune affectation n'est initialisée
     */
    private void verifierAffectationPrete() {
        if (affectationCourante == null) {
            throw new IllegalStateException("Aucune affectation n'est encore initialisée.");
        }
    }
}