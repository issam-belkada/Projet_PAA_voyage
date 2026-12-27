package voyage.io;

/**
 * Signale qu'un fichier de description de groupe ne respecte pas le format attendu.
 * <p>
 * L'exception porte le numéro de la ligne fautive et une explication en français simple,
 * destinée à être affichée telle quelle à l'utilisateur. Un numéro de ligne égal à 0 signifie
 * que l'erreur ne concerne pas une ligne précise (par exemple une information manquante
 * constatée à la fin du fichier).
 */
public class FormatFichierException extends Exception {

	/** Version de la classe pour la sérialisation (toute exception est sérialisable). */
	private static final long serialVersionUID = 1L;

	/** Numéro de la ligne fautive (à partir de 1), ou 0 si aucune ligne n'est concernée. */
	private final int numeroLigne;

	/** Explication de l'erreur, sans le numéro de ligne. */
	private final String detail;

	/**
	 * Crée une erreur de format.
	 *
	 * @param numeroLigne le numéro de la ligne fautive (à partir de 1), ou 0 si aucune ligne n'est concernée
	 * @param detail l'explication de l'erreur
	 */
	public FormatFichierException(int numeroLigne, String detail) {
		super(construireMessage(numeroLigne, detail));
		this.numeroLigne = numeroLigne;
		this.detail = detail;
	}

	/**
	 * @return le numéro de la ligne fautive, ou 0 si aucune ligne n'est concernée
	 */
	public int getNumeroLigne() {
		return numeroLigne;
	}

	/**
	 * @return l'explication de l'erreur, sans le numéro de ligne
	 */
	public String getDetail() {
		return detail;
	}

	/**
	 * Construit le message complet : « Ligne 3 : ... » ou, sans ligne, l'explication seule.
	 *
	 * @param numeroLigne le numéro de la ligne fautive, ou 0
	 * @param detail l'explication de l'erreur
	 * @return le message complet
	 */
	private static String construireMessage(int numeroLigne, String detail) {
		if (numeroLigne > 0)
			return "Ligne " + numeroLigne + " : " + detail;
		if (detail == null || detail.isEmpty())
			return "";
		return Character.toUpperCase(detail.charAt(0)) + detail.substring(1);
	}
}