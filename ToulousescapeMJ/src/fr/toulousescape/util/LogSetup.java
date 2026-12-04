package fr.toulousescape.util;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Configuration unique des logs, appelee en toute premiere ligne de Main.
 *
 * - Fichiers dans <racine>/logs/, un par lancement : LogicielGM_aaaa-mm-jj_hh-mm-ss_<n>.log,
 *   en UTF-8, 10 Mo au plus par fichier et 5 fichiers au plus par lancement.
 * - Reglages lus dans <racine>/config.properties :
 *   log.level (INFO par defaut, FINE pour le detail) et log.retention.days (14 par defaut).
 * - Au demarrage, suppression des logs plus vieux que la retention ; les anciens logs
 *   de la racine sont d'abord deplaces dans logs/.
 * - Les exceptions non attrapees (thread Swing, timers, threads) sont journalisees.
 *
 * Chaque classe utilise ensuite Logger.getLogger(MaClasse.class.getName()).
 */
public final class LogSetup {

	/** Dossier des logs, termine par un separateur. */
	public static final String LOG_DIR = ResourcePaths.ROOT + "logs" + File.separator;

	public static final String LEVEL_KEY = "log.level";
	public static final String RETENTION_KEY = "log.retention.days";

	private static final String PREFIX = "LogicielGM_";
	private static final int DEFAULT_RETENTION_DAYS = 14;
	private static final int MAX_FILE_SIZE = 10 * 1024 * 1024;
	private static final int MAX_FILES = 5;

	/** Logger parent de toutes les classes du logiciel. */
	private static final Logger APP_LOGGER = Logger.getLogger("fr.toulousescape");

	private static final Logger LOG = Logger.getLogger(LogSetup.class.getName());

	private LogSetup() {
	}

	public static void init() {
		File dir = new File(LOG_DIR);
		dir.mkdirs();

		// 1. Handlers : fichier (UTF-8) et console (pour le developpement)
		Logger root = Logger.getLogger("");
		for (Handler h : root.getHandlers()) {
			root.removeHandler(h);
		}
		LineFormatter formatter = new LineFormatter();
		ConsoleHandler console = new ConsoleHandler();
		console.setLevel(Level.ALL);
		console.setFormatter(formatter);
		root.addHandler(console);
		String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
		String pattern = new File(dir, PREFIX + stamp + "_%g.log").getAbsolutePath().replace('\\', '/');
		try {
			FileHandler file = new FileHandler(pattern, MAX_FILE_SIZE, MAX_FILES, false);
			file.setEncoding("UTF-8");
			file.setLevel(Level.ALL);
			file.setFormatter(formatter);
			root.addHandler(file);
		} catch (IOException | SecurityException e) {
			LOG.log(Level.SEVERE, "Fichier de log impossible a creer (" + pattern + "), logs en console seulement", e);
		}

		// 2. Exceptions non attrapees
		Thread.setDefaultUncaughtExceptionHandler((thread, e) ->
				LOG.log(Level.SEVERE, "Exception non attrapée dans le thread " + thread.getName(), e));

		// 3. Reglages (lus apres les handlers, pour journaliser une eventuelle conversion du fichier)
		Properties config = readConfig();
		Level level = parseLevel(config.getProperty(LEVEL_KEY));
		APP_LOGGER.setLevel(level);
		int retentionDays = parseRetention(config.getProperty(RETENTION_KEY));

		// 4. Menage
		moveOldRootLogs(dir);
		deleteOldLogs(dir, retentionDays);

		LOG.info("Démarrage ToulousescapeMJ version " + Version.VERSION
				+ " | Java " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")"
				+ " | " + System.getProperty("os.name") + " " + System.getProperty("os.version")
				+ " " + System.getProperty("os.arch"));
		LOG.info("Racine des données : " + new File(ResourcePaths.ROOT).getAbsolutePath()
				+ " | logs : " + dir.getAbsolutePath()
				+ " | niveau " + level.getName() + " | rétention " + retentionDays + " jours");
	}

	private static Properties readConfig() {
		File configFile = new File(ResourcePaths.ROOT + "config.properties");
		if (configFile.exists()) {
			try {
				return PropertiesFiles.load(configFile);
			} catch (IOException e) {
				LOG.log(Level.WARNING, "Lecture impossible de " + configFile.getAbsolutePath(), e);
			}
		}
		return new Properties();
	}

	private static Level parseLevel(String value) {
		if (value != null && !value.isBlank()) {
			try {
				return Level.parse(value.trim().toUpperCase());
			} catch (IllegalArgumentException e) {
				LOG.warning("Valeur de " + LEVEL_KEY + " invalide : \"" + value + "\", INFO utilisé");
			}
		}
		return Level.INFO;
	}

	private static int parseRetention(String value) {
		if (value != null && !value.isBlank()) {
			try {
				int days = Integer.parseInt(value.trim());
				if (days > 0) {
					return days;
				}
			} catch (NumberFormatException e) {
				// valeur par defaut ci-dessous
			}
			LOG.warning("Valeur de " + RETENTION_KEY + " invalide : \"" + value + "\", "
					+ DEFAULT_RETENTION_DAYS + " jours utilisés");
		}
		return DEFAULT_RETENTION_DAYS;
	}

	/** Deplace dans logs/ les logs des anciennes versions, ecrits a la racine. */
	private static void moveOldRootLogs(File dir) {
		File[] old = new File(ResourcePaths.ROOT).listFiles((d, name) -> name.startsWith(PREFIX)
				&& (name.endsWith(".log") || name.endsWith(".log.lck")));
		if (old == null) {
			return;
		}
		int moved = 0;
		for (File f : old) {
			if (f.getName().endsWith(".lck")) {
				f.delete(); // echoue sans bruit si un autre logiciel lance l'utilise encore
				continue;
			}
			try {
				Files.move(f.toPath(), new File(dir, f.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
				moved++;
			} catch (IOException e) {
				LOG.log(Level.WARNING, "Ancien log non déplacé : " + f.getAbsolutePath(), e);
			}
		}
		if (moved > 0) {
			LOG.info(moved + " ancien(s) log(s) déplacé(s) de la racine vers " + dir.getAbsolutePath());
		}
	}

	/** Supprime les logs plus vieux que la retention, et les .lck orphelins. */
	private static void deleteOldLogs(File dir, int retentionDays) {
		File[] files = dir.listFiles((d, name) -> name.startsWith(PREFIX));
		if (files == null) {
			return;
		}
		long limit = System.currentTimeMillis() - retentionDays * 24L * 3600 * 1000;
		int deleted = 0;
		for (File f : files) {
			if (f.getName().endsWith(".lck")) {
				// Le .lck du lancement en cours est verrouille : la suppression echoue sans bruit.
				f.delete();
			} else if (f.lastModified() < limit && f.delete()) {
				deleted++;
			}
		}
		if (deleted > 0) {
			LOG.info(deleted + " log(s) de plus de " + retentionDays + " jours supprimé(s)");
		}
	}

	/** Format : 2026-12-04 14:03:12.345 INFO    [AWT-EventQueue-0] ChronoPanel - message */
	static final class LineFormatter extends Formatter {

		private static final DateTimeFormatter TIME =
				DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

		@Override
		public String format(LogRecord r) {
			StringBuilder sb = new StringBuilder(160);
			sb.append(TIME.format(Instant.ofEpochMilli(r.getMillis()))).append(' ');
			sb.append(String.format("%-7s", r.getLevel().getName()));
			sb.append(" [").append(Thread.currentThread().getName()).append("] ");
			String name = r.getLoggerName();
			sb.append(name == null ? "" : name.substring(name.lastIndexOf('.') + 1));
			sb.append(" - ").append(formatMessage(r)).append(System.lineSeparator());
			if (r.getThrown() != null) {
				StringWriter sw = new StringWriter();
				r.getThrown().printStackTrace(new PrintWriter(sw));
				sb.append(sw);
			}
			return sb.toString();
		}
	}
}
