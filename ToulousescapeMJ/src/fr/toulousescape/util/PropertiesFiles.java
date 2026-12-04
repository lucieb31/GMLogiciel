package fr.toulousescape.util;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Lecture et ecriture des fichiers .properties, toujours en UTF-8.
 *
 * Un fichier qui n'est pas de l'UTF-8 valide est considere comme du Cp1252
 * (anciens fichiers) : il est converti en UTF-8 a sa premiere lecture, apres
 * une copie de l'original dans <fichier>.cp1252.bak. Un fichier deja en UTF-8
 * n'est jamais reecrit par la lecture.
 */
public final class PropertiesFiles {

	private static final Charset CP1252 = Charset.forName("windows-1252");

	private static final String BACKUP_SUFFIX = ".cp1252.bak";

	private static final Logger LOGGER = Logger.getLogger(PropertiesFiles.class.getName());

	private PropertiesFiles() {
	}

	/** Lit le fichier dans un nouvel objet Properties. */
	public static Properties load(File file) throws IOException {
		Properties props = new Properties();
		load(props, file);
		return props;
	}

	/** Lit le fichier dans props (en convertissant d'abord un fichier Cp1252 en UTF-8). */
	public static void load(Properties props, File file) throws IOException {
		String text = readText(file);
		if (text.startsWith("\uFEFF")) {
			text = text.substring(1);
		}
		props.load(new StringReader(text));
		LOGGER.fine("Lecture de " + file.getPath() + " : " + props.size() + " entrées");
	}

	/** Ecrit props dans le fichier, en UTF-8. */
	public static void store(Properties props, File file, String comment) throws IOException {
		try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
			props.store(writer, comment);
		}
		LOGGER.info("Écriture de " + file.getPath() + " : " + props.size() + " entrées");
	}

	private static String readText(File file) throws IOException {
		Path path = file.toPath();
		byte[] bytes = Files.readAllBytes(path);
		try {
			return StandardCharsets.UTF_8.newDecoder()
					.onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT)
					.decode(ByteBuffer.wrap(bytes))
					.toString();
		} catch (CharacterCodingException notUtf8) {
			String text = new String(bytes, CP1252);
			convertToUtf8(path, text);
			return text;
		}
	}

	private static void convertToUtf8(Path path, String text) {
		Path backup = path.resolveSibling(path.getFileName() + BACKUP_SUFFIX);
		try {
			if (!Files.exists(backup)) {
				Files.copy(path, backup);
			}
			Files.write(path, text.getBytes(StandardCharsets.UTF_8));
			LOGGER.info("Fichier converti de Cp1252 en UTF-8 : " + path.toAbsolutePath()
					+ " (original : " + backup.getFileName() + ")");
		} catch (IOException e) {
			// Le contenu reste lisible (decode en Cp1252) ; la conversion sera retentee au prochain lancement.
			LOGGER.warning("Conversion en UTF-8 impossible pour " + path.toAbsolutePath() + " : " + e);
		}
	}
}
