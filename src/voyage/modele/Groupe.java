package voyage.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Représente le problème à résoudre : les personnes, les chambres, les relations
 * « ne s'aiment pas » et les préférences de chacun.
 * <p>
 * Un groupe décrit l'énoncé et ne change plus une fois configuré. Une solution est une
 * {@link Affectation}, dont le coût (nombre de personnes jalouses) est calculé ici,
 * puisque c'est le groupe qui connaît les préférences et les relations.
 * <p>
 * Cette classe ne fait aucune entrée-sortie : les erreurs sont signalées par des
 * exceptions dont le message est destiné à être affiché à l'utilisateur.
 */
public class Groupe {

	/** Personnes du groupe, indexées par leur nom, dans l'ordre d'ajout. */
	private final Map<String, Personne> personnes;

	/** Chambres du groupe, indexées par leur nom, dans l'ordre d'ajout. */
	private final Map<String, Chambre> chambres;

	/**
	 * Crée un groupe vide.
	 */
	public Groupe() {
		this.personnes = new LinkedHashMap<>();
		this.chambres = new LinkedHashMap<>();
	}

	/**
	 * Ajoute une personne au groupe.
	 *
	 * @param nom le nom de la personne
	 * @return la personne créée
	 * @throws IllegalArgumentException si le nom est vide ou si une personne porte déjà ce nom
	 */
	public Personne ajouterPersonne(String nom) {
		if (personnes.containsKey(nom))
			throw new IllegalArgumentException("La personne " + nom + " est déjà définie.");
		Personne p = new Personne(nom);
		personnes.put(nom, p);
		return p;
	}

	/**
	 * Ajoute une chambre au groupe.
	 *
	 * @param nom le nom de la chambre
	 * @return la chambre créée
	 * @throws IllegalArgumentException si le nom est vide ou si une chambre porte déjà ce nom
	 */
	public Chambre ajouterChambre(String nom) {
		if (chambres.containsKey(nom))
			throw new IllegalArgumentException("La chambre " + nom + " est déjà définie.");
		Chambre c = new Chambre(nom);
		chambres.put(nom, c);
		return c;
	}

	/**
	 * Ajoute la relation « ne s'aiment pas » entre deux personnes, dans les deux sens.
	 *
	 * @param nomA nom de la première personne
	 * @param nomB nom de la seconde personne
	 * @throws IllegalArgumentException si une personne n'existe pas, si les deux noms sont
	 *         identiques ou si la relation existe déjà (dans un sens ou dans l'autre)
	 */
	public void ajouterRelation(String nomA, String nomB) {
		Personne a = personneExistante(nomA);
		Personne b = personneExistante(nomB);
		if (a.equals(b))
			throw new IllegalArgumentException("Une personne ne peut pas se détester elle-même (" + nomA + ").");
		if (a.aPourEnnemi(b))
			throw new IllegalArgumentException("La relation entre " + nomA + " et " + nomB + " est déjà définie.");
		a.ajouterEnnemi(b);
		b.ajouterEnnemi(a);
	}

	/**
	 * Définit les préférences d'une personne. Les anciennes préférences sont remplacées.
	 *
	 * @param nom le nom de la personne
	 * @param nomsChambres les noms des chambres, de la plus préférée à la moins préférée
	 * @throws IllegalArgumentException si la personne ou une chambre n'existe pas, si le nombre
	 *         de chambres n'est pas égal au nombre de chambres du groupe ou si une chambre est répétée
	 */
	public void definirPreferences(String nom, List<String> nomsChambres) {
		Personne p = personneExistante(nom);
		if (nomsChambres.size() != chambres.size())
			throw new IllegalArgumentException("Il faut classer exactement " + chambres.size()
					+ " chambres pour " + nom + ", mais " + nomsChambres.size() + " ont été données.");
		List<Chambre> liste = new ArrayList<>();
		for (String nomChambre : nomsChambres) {
			Chambre c = chambres.get(nomChambre);
			if (c == null)
				throw new IllegalArgumentException("La chambre " + nomChambre + " n'existe pas.");
			if (liste.contains(c))
				throw new IllegalArgumentException("La chambre " + nomChambre + " apparaît plusieurs fois.");
			liste.add(c);
		}
		p.definirPreferences(liste);
	}

	/**
	 * Cherche les personnes dont les préférences sont absentes ou incomplètes.
	 *
	 * @return la liste de ces personnes (vide si tout est correct)
	 */
	public List<Personne> verifierPreferences() {
		List<Personne> fautifs = new ArrayList<>();
		for (Personne p : personnes.values()) {
			if (!p.aPreferencesCompletes(chambres.size()))
				fautifs.add(p);
		}
		return fautifs;
	}

	/**
	 * @param nom le nom cherché
	 * @return la personne, ou null si elle n'existe pas
	 */
	public Personne getPersonne(String nom) {
		return personnes.get(nom);
	}

	/**
	 * @param nom le nom cherché
	 * @return la chambre, ou null si elle n'existe pas
	 */
	public Chambre getChambre(String nom) {
		return chambres.get(nom);
	}

	/**
	 * @return une vue non modifiable des personnes, dans l'ordre d'ajout
	 */
	public List<Personne> getPersonnes() {
		return Collections.unmodifiableList(new ArrayList<>(personnes.values()));
	}

	/**
	 * @return une vue non modifiable des chambres, dans l'ordre d'ajout
	 */
	public List<Chambre> getChambres() {
		return Collections.unmodifiableList(new ArrayList<>(chambres.values()));
	}

	/**
	 * @return le nombre de personnes
	 */
	public int getNbPersonnes() {
		return personnes.size();
	}

	/**
	 * @return le nombre de chambres
	 */
	public int getNbChambres() {
		return chambres.size();
	}

	/**
	 * Calcule l'affectation naïve : dans l'ordre d'ajout, chaque personne reçoit sa chambre
	 * préférée parmi celles encore libres.
	 *
	 * @return la nouvelle affectation
	 * @throws IllegalStateException si le groupe n'a pas autant de personnes que de chambres
	 *         ou si des préférences sont absentes ou incomplètes
	 */
	public Affectation affectationNaive() {
		verifierPret();
		Affectation aff = new Affectation();
		for (Personne p : personnes.values()) {
			for (Chambre c : p.getPreferencesOrdonnees()) {
				if (aff.estLibre(c)) {
					aff.affecter(p, c);
					break;
				}
			}
		}
		return aff;
	}

	/**
	 * Dit si une personne est jalouse : l'une des personnes qu'elle n'aime pas possède une
	 * chambre qu'elle préfère à la sienne.
	 *
	 * @param aff l'affectation étudiée
	 * @param p la personne testée
	 * @return vrai si elle est jalouse
	 * @throws IllegalArgumentException si la personne n'a pas de chambre dans l'affectation
	 */
	public boolean estJalouse(Affectation aff, Personne p) {
		Chambre sienne = aff.getChambre(p);
		if (sienne == null)
			throw new IllegalArgumentException(p + " n'a pas de chambre dans cette affectation.");
		for (Personne q : p.getEnnemis()) {
			Chambre autre = aff.getChambre(q);
			if (autre != null && p.prefere(autre, sienne))
				return true;
		}
		return false;
	}

	/**
	 * @param aff l'affectation étudiée
	 * @return les personnes jalouses, dans l'ordre du groupe
	 */
	public List<Personne> personnesJalouses(Affectation aff) {
		List<Personne> jalouses = new ArrayList<>();
		for (Personne p : personnes.values()) {
			if (estJalouse(aff, p))
				jalouses.add(p);
		}
		return jalouses;
	}

	/**
	 * Calcule le coût d'une affectation : le nombre de personnes jalouses (chacune comptée une
	 * seule fois, même si elle est jalouse de plusieurs personnes).
	 *
	 * @param aff l'affectation étudiée
	 * @return le nombre de personnes jalouses
	 */
	public int cout(Affectation aff) {
		return personnesJalouses(aff).size();
	}

	/**
	 * Vérifie que le groupe est utilisable pour chercher une affectation.
	 *
	 * @throws IllegalStateException si le groupe est vide, s'il n'y a pas autant de personnes
	 *         que de chambres ou si des préférences sont absentes ou incomplètes
	 */
	private void verifierPret() {
		if (personnes.isEmpty())
			throw new IllegalStateException("Le groupe ne contient aucune personne.");
		if (personnes.size() != chambres.size())
			throw new IllegalStateException("Il y a " + personnes.size() + " personne(s) mais "
					+ chambres.size() + " chambre(s).");
		List<Personne> fautifs = verifierPreferences();
		if (!fautifs.isEmpty())
			throw new IllegalStateException("Préférences absentes ou incomplètes pour : " + fautifs);
	}

	/**
	 * @param nom le nom cherché
	 * @return la personne correspondante
	 * @throws IllegalArgumentException si elle n'existe pas
	 */
	private Personne personneExistante(String nom) {
		Personne p = personnes.get(nom);
		if (p == null)
			throw new IllegalArgumentException("La personne " + nom + " n'existe pas.");
		return p;
	}
}