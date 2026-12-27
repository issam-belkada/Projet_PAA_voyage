package voyage.appli;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import voyage.modele.Groupe;

/**
 * Brouillon d'un groupe construit à la main : on peut ajouter et retirer des personnes, des
 * chambres et des relations dans n'importe quel ordre, puis obtenir le {@link Groupe} final.
 * <p>
 * Les préférences sont obligatoires : le classement de chaque personne est vide au départ et doit
 * contenir toutes les chambres pour que le groupe puisse être créé.
 * <p>
 * Cette classe ne dépend pas de l'interface graphique. Les erreurs sont signalées par des
 * exceptions dont le message est destiné à l'utilisateur.
 */
public class ConstructeurGroupe {

    /**
     * Relation « ne s'aiment pas » entre deux personnes.
     *
     * @param personneA le nom de la première personne
     * @param personneB le nom de la seconde personne
     */
    public record Relation(String personneA, String personneB) {

        /**
         * Indique si la relation concerne une personne.
         *
         * @param nom le nom de la personne
         * @return vrai si elle est l'une des deux personnes
         */
        public boolean concerne(String nom) {
            return personneA.equals(nom) || personneB.equals(nom);
        }

        @Override
        public String toString() {
            return personneA + " et " + personneB;
        }
    }

    /** Chambres déjà classées par chaque personne, dans l'ordre d'ajout des personnes. */
    private final Map<String, List<String>> preferences = new LinkedHashMap<>();

    /** Noms des chambres, dans l'ordre d'ajout. */
    private final List<String> chambres = new ArrayList<>();

    /** Relations « ne s'aiment pas », dans l'ordre d'ajout. */
    private final List<Relation> relations = new ArrayList<>();

    /** Crée un brouillon vide. */
    public ConstructeurGroupe() {
        // rien à initialiser : les listes sont vides
    }

    /**
     * Ajoute une personne, dont le classement est vide.
     *
     * @param nom le nom de la personne
     * @throws IllegalArgumentException si le nom est invalide ou déjà utilisé
     */
    public void ajouterPersonne(String nom) {
        String propre = verifierNom(nom);
        if (preferences.containsKey(propre)) {
            throw new IllegalArgumentException("La personne " + propre + " existe déjà.");
        }
        preferences.put(propre, new ArrayList<>());
    }

    /**
     * Ajoute une chambre, que chaque personne devra classer.
     *
     * @param nom le nom de la chambre
     * @throws IllegalArgumentException si le nom est invalide ou déjà utilisé
     */
    public void ajouterChambre(String nom) {
        String propre = verifierNom(nom);
        if (chambres.contains(propre)) {
            throw new IllegalArgumentException("La chambre " + propre + " existe déjà.");
        }
        chambres.add(propre);
    }

    /**
     * Ajoute une chambre à la suite du classement d'une personne : la première ajoutée est la préférée.
     *
     * @param nom le nom de la personne
     * @param chambre le nom de la chambre
     * @throws IllegalArgumentException si la personne ou la chambre n'existe pas, ou si la chambre
     *         est déjà classée
     */
    public void ajouterPreference(String nom, String chambre) {
        verifierPersonne(nom);
        if (chambre == null) {
            throw new IllegalArgumentException("Choisissez une chambre.");
        }
        if (!chambres.contains(chambre)) {
            throw new IllegalArgumentException("La chambre " + chambre + " n'existe pas.");
        }
        List<String> classement = preferences.get(nom);
        if (classement.contains(chambre)) {
            throw new IllegalArgumentException("La chambre " + chambre + " est déjà classée.");
        }
        classement.add(chambre);
    }

    /**
     * Retire une chambre du classement d'une personne. Sans effet si elle n'est pas classée.
     *
     * @param nom le nom de la personne
     * @param chambre le nom de la chambre
     * @throws IllegalArgumentException si la personne n'existe pas
     */
    public void supprimerPreference(String nom, String chambre) {
        verifierPersonne(nom);
        preferences.get(nom).remove(chambre);
    }

    /**
     * Ajoute une relation « ne s'aiment pas », valable dans les deux sens.
     *
     * @param nomA le nom de la première personne
     * @param nomB le nom de la seconde personne
     * @throws IllegalArgumentException si une personne n'existe pas, si les deux sont identiques
     *         ou si la relation existe déjà
     */
    public void ajouterRelation(String nomA, String nomB) {
        verifierPersonne(nomA);
        verifierPersonne(nomB);
        if (nomA.equals(nomB)) {
            throw new IllegalArgumentException("Il faut deux personnes différentes.");
        }
        for (Relation r : relations) {
            if (r.concerne(nomA) && r.concerne(nomB)) {
                throw new IllegalArgumentException(
                        "La relation entre " + nomA + " et " + nomB + " existe déjà.");
            }
        }
        relations.add(new Relation(nomA, nomB));
    }

    /**
     * Retire une personne et toutes ses relations. Sans effet si elle n'existe pas.
     *
     * @param nom le nom de la personne
     */
    public void supprimerPersonne(String nom) {
        preferences.remove(nom);
        relations.removeIf(r -> r.concerne(nom));
    }

    /**
     * Retire une chambre, y compris des classements. Sans effet si elle n'existe pas.
     *
     * @param nom le nom de la chambre
     */
    public void supprimerChambre(String nom) {
        chambres.remove(nom);
        for (List<String> classement : preferences.values()) {
            classement.remove(nom);
        }
    }

    /**
     * Retire une relation. Sans effet si elle n'existe pas.
     *
     * @param relation la relation à retirer
     */
    public void supprimerRelation(Relation relation) {
        relations.remove(relation);
    }

    /**
     * Déplace une chambre dans le classement d'une personne. Le déplacement s'arrête aux
     * extrémités du classement.
     *
     * @param nom le nom de la personne
     * @param indice la position actuelle de la chambre (0 = préférée)
     * @param decalage le déplacement : négatif vers les préférées, positif vers les moins aimées
     * @return la nouvelle position de la chambre
     * @throws IllegalArgumentException si la personne ou la position n'existe pas
     */
    public int deplacerChambre(String nom, int indice, int decalage) {
        verifierPersonne(nom);
        List<String> classement = preferences.get(nom);
        if (indice < 0 || indice >= classement.size()) {
            throw new IllegalArgumentException("Choisissez une chambre à déplacer.");
        }
        int cible = Math.max(0, Math.min(classement.size() - 1, indice + decalage));
        classement.add(cible, classement.remove(indice));
        return cible;
    }

    /** Efface tout le brouillon. */
    public void vider() {
        preferences.clear();
        chambres.clear();
        relations.clear();
    }

    /**
     * Donne les personnes du brouillon.
     *
     * @return les noms, dans l'ordre d'ajout
     */
    public List<String> getPersonnes() {
        return List.copyOf(preferences.keySet());
    }

    /**
     * Donne les chambres du brouillon.
     *
     * @return les noms, dans l'ordre d'ajout
     */
    public List<String> getChambres() {
        return Collections.unmodifiableList(chambres);
    }

    /**
     * Donne les relations du brouillon.
     *
     * @return les relations, dans l'ordre d'ajout
     */
    public List<Relation> getRelations() {
        return Collections.unmodifiableList(relations);
    }

    /**
     * Donne le classement des chambres d'une personne.
     *
     * @param nom le nom de la personne
     * @return les chambres déjà classées, de la préférée à la moins aimée
     * @throws IllegalArgumentException si la personne n'existe pas
     */
    public List<String> getPreferences(String nom) {
        verifierPersonne(nom);
        return Collections.unmodifiableList(preferences.get(nom));
    }

    /**
     * Donne les chambres qu'une personne n'a pas encore classées.
     *
     * @param nom le nom de la personne
     * @return les chambres restantes, dans l'ordre d'ajout
     * @throws IllegalArgumentException si la personne n'existe pas
     */
    public List<String> getChambresAClasser(String nom) {
        verifierPersonne(nom);
        List<String> restantes = new ArrayList<>(chambres);
        restantes.removeAll(preferences.get(nom));
        return restantes;
    }

    /**
     * Cherche les personnes qui n'ont pas classé toutes les chambres.
     *
     * @return leurs noms, dans l'ordre d'ajout (liste vide si tout est complet)
     */
    public List<String> getPersonnesACompleter() {
        List<String> noms = new ArrayList<>();
        for (String nom : preferences.keySet()) {
            if (!getChambresAClasser(nom).isEmpty()) {
                noms.add(nom);
            }
        }
        return noms;
    }

    /**
     * Crée le groupe décrit par le brouillon, qui reste modifiable ensuite.
     *
     * @return un nouveau groupe, prêt à être résolu
     * @throws IllegalStateException s'il n'y a aucune personne, pas autant de personnes que de chambres,
     *         ou si une personne n'a pas classé toutes les chambres
     */
    public Groupe construire() {
        if (preferences.isEmpty()) {
            throw new IllegalStateException("Ajoutez au moins une personne.");
        }
        if (preferences.size() != chambres.size()) {
            throw new IllegalStateException("Il faut autant de personnes que de chambres : il y a "
                    + preferences.size() + " personne(s) et " + chambres.size() + " chambre(s).");
        }
        List<String> aCompleter = getPersonnesACompleter();
        if (!aCompleter.isEmpty()) {
            throw new IllegalStateException("Les préférences sont obligatoires. Il faut classer toutes les "
                    + "chambres pour : " + String.join(", ", aCompleter) + ".");
        }
        Groupe groupe = new Groupe();
        for (String personne : preferences.keySet()) {
            groupe.ajouterPersonne(personne);
        }
        for (String chambre : chambres) {
            groupe.ajouterChambre(chambre);
        }
        for (Relation r : relations) {
            groupe.ajouterRelation(r.personneA(), r.personneB());
        }
        for (Map.Entry<String, List<String>> e : preferences.entrySet()) {
            groupe.definirPreferences(e.getKey(), e.getValue());
        }
        return groupe;
    }

    /**
     * Vérifie qu'un nom pourra être écrit dans un fichier de groupe : seulement des lettres, des
     * chiffres ou « _ ».
     *
     * @param nom le nom saisi
     * @return le nom sans espaces autour
     * @throws IllegalArgumentException si le nom est vide ou contient un autre caractère
     */
    private static String verifierNom(String nom) {
        String propre = nom == null ? "" : nom.trim();
        if (propre.isEmpty()) {
            throw new IllegalArgumentException("Le nom ne peut pas être vide.");
        }
        if (!propre.chars().allMatch(c -> Character.isLetterOrDigit(c) || c == '_')) {
            throw new IllegalArgumentException("Le nom « " + propre
                    + " » n'est pas valide : utilisez seulement des lettres, des chiffres et _.");
        }
        return propre;
    }

    /**
     * Vérifie qu'une personne existe.
     *
     * @param nom le nom de la personne
     * @throws IllegalArgumentException si elle n'existe pas
     */
    private void verifierPersonne(String nom) {
        if (nom == null) {
            throw new IllegalArgumentException("Choisissez une personne.");
        }
        if (!preferences.containsKey(nom)) {
            throw new IllegalArgumentException("La personne " + nom + " n'existe pas.");
        }
    }
}