package fr.toulousescape.util;

/**
 * Version du logiciel, ecrite dans le log au demarrage.
 * A mettre a jour a chaque livraison (meme numero que build-jar.bat).
 */
public final class Version {

	/** Numero de version, celui du JAR livre (toulousescape_v<NUMERO>.jar). */
	public static final String NUMERO = "32";

	/** Date de livraison, au format aaaamm. */
	public static final String LIVRAISON = "202612";

	/** Version complete, par exemple "32 (202612)". */
	public static final String VERSION = NUMERO + " (" + LIVRAISON + ")";

	private Version() {
	}
}
