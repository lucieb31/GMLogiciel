package fr.toulousescape.util;

import java.io.File;

/**
 * Emplacement des donnees du logiciel.
 *
 * La racine vaut la propriete systeme -Dtoulousescape.resources=<dossier>,
 * ou "resources" par defaut (relatif au repertoire de lancement, comme en prod).
 *
 * Organisation d'une racine :
 *   config.properties      salle.selected, first_start
 *   <pseudo>.properties    configuration de la salle
 *   <pseudo>/              enigmes, indices, images, sons, musiques
 *   tools/                 icones et sons systeme (DING.mp3, alarm.mp3)
 */
public final class ResourcePaths {

	/** Racine des donnees, terminee par un separateur. */
	public static final String ROOT = System.getProperty("toulousescape.resources", "resources") + File.separator;

	/** Dossier des icones et sons systeme, termine par un separateur. */
	public static final String TOOLS = ROOT + "tools" + File.separator;

	private ResourcePaths() {
	}
}
