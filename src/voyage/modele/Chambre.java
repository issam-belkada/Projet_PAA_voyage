package voyage.modele;

/**
 * Représente une chambre du voyage, identifiée par son nom (par exemple "salon1" ou "3").
 * <p>
 * Une chambre est immuable : son nom ne change jamais après sa création. Elle ne connaît
 * pas son occupant, c'est la classe {@link Affectation} qui porte cette information.
 */
public class Chambre {

	/** Nom de la chambre, identifiant unique dans un groupe. */
	private final String nom;

	/**
	 * Crée une chambre.
	 *
	 * @param nom le nom de la chambre
	 * @throws IllegalArgumentException si le nom est absent ou vide
	 */
	public Chambre(String nom) {
		if (nom == null || nom.isBlank())
			throw new IllegalArgumentException("Le nom d'une chambre ne peut pas être vide.");
		this.nom = nom;
	}

	/**
	 * @return le nom de la chambre
	 */
	public String getNom() {
		return nom;
	}

	@Override
	public int hashCode() {
		return nom.hashCode();
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null || getClass() != obj.getClass())
			return false;
		Chambre autre = (Chambre) obj;
		return nom.equals(autre.nom);
	}

	@Override
	public String toString() {
		return nom;
	}
}