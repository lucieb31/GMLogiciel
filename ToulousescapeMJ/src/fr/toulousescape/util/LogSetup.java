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
 * - Fichiers dans <racine>/logs/, en UTF-8, 10 Mo au plus par fichier et 5 fichiers au plus :
 *   LogicielGM_aaaa-mm-jj_hh-mm-ss_lancement_<n>.log  demarrage et tout ce qui se passe entre deux sessions ;
 *   LogicielGM_aaaa-mm-jj_hh-mm-ss_session-<id>_<n>.log  une session synchronisee ;
 *   LogicielGM_aaaa-mm-jj_hh-mm-ss_session-horsligne_<n>.log  une session hors ligne.
 *   Les lignes d'une session ne vont que dans son fichier (pas de doublon), qui commence
 *   par un rappel de l'environnement (version, salle, sortie audio, ecrans).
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

	private static final LineFormatter FORMATTER = new LineFormatter();

	/** Handler unique branche sur le logger racine : il ecrit dans le fichier actif. */
	private static final SwitchHandler SWITCH = new SwitchHandler();

	private static File logDir;
	private static FileHandler launchHandler;
	private static String launchFileName;
	private static FileHandler sessionHandler;
	private static String sessionLabel;
	private static Level level = Level.INFO;
	private static Runnable sessionHeader;
	private static String lastOpenedName;

	private LogSetup() {
	}

	public static void init() {
		File dir = new File(LOG_DIR);
		dir.mkdirs();
		logDir = dir;

		// 1. Handlers : fichier actif (UTF-8) et console (pour le developpement)
		Logger root = Logger.getLogger("");
		for (Handler h : root.getHandlers()) {
			root.removeHandler(h);
		}
		ConsoleHandler console = new ConsoleHandler();
		console.setLevel(Level.ALL);
		console.setFormatter(FORMATTER);
		root.addHandler(console);
		SWITCH.setLevel(Level.ALL);
		root.addHandler(SWITCH);
		launchHandler = openFile("lancement");
		if (launchHandler != null) {
			launchFileName = lastOpenedName;
			SWITCH.setTarget(launchHandler);
		}

		// 2. Exceptions non attrapees
		Thread.setDefaultUncaughtExceptionHandler((thread, e) ->
				LOG.log(Level.SEVERE, "Exception non attrapée dans le thread " + thread.getName(), e));

		// 3. Reglages (lus apres les handlers, pour journaliser une eventuelle conversion du fichier)
		Properties config = readConfig();
		level = parseLevel(config.getProperty(LEVEL_KEY));
		APP_LOGGER.setLevel(level);
		int retentionDays = parseRetention(config.getProperty(RETENTION_KEY));

		// 4. Menage
		moveOldRootLogs(dir);
		deleteOldLogs(dir, retentionDays);

		logVersion();
		LOG.info("Rétention des logs : " + retentionDays + " jours");
	}

	/** Version, Java, Windows et racine : en tete du fichier de lancement et de chaque session. */
	private static void logVersion() {
		LOG.info("Démarrage ToulousescapeMJ version " + Version.VERSION
				+ " | Java " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")"
				+ " | " + System.getProperty("os.name") + " " + System.getProperty("os.version")
				+ " " + System.getProperty("os.arch"));
		LOG.info("Racine des données : " + new File(ResourcePaths.ROOT).getAbsolutePath()
				+ " | logs : " + (logDir == null ? "?" : logDir.getAbsolutePath())
				+ " | niveau " + level.getName());
	}

	/** Rappel de l'environnement (salle, sortie audio, ecrans) ecrit en tete de chaque session. */
	public static void setSessionHeader(Runnable header) {
		sessionHeader = header;
	}

	/** Libelle de la session en cours ("session-123", "session-horsligne"), ou null. */
	public static synchronized String currentSession() {
		return sessionLabel;
	}

	/**
	 * Ouvre le fichier de log d'une session. Sans effet si cette session est deja ouverte
	 * (le polling renvoie le meme id toutes les 2 s). Une autre session encore ouverte est fermee.
	 */
	public static synchronized void startSession(String label) {
		String clean = label.replaceAll("[^A-Za-z0-9-]", "_");
		if (clean.equals(sessionLabel) || logDir == null) {
			return;
		}
		if (sessionLabel != null) {
			LOG.warning("Fermeture de " + sessionLabel + " sans Stop (remplacée par " + clean + ")");
			endSession();
		}
		FileHandler handler = openFile(clean);
		if (handler == null) {
			return; // les lignes restent dans le fichier de lancement
		}
		LOG.info("Ouverture de " + clean + " : journal dans " + lastOpenedName);
		sessionHandler = handler;
		sessionLabel = clean;
		SWITCH.setTarget(handler);
		LOG.info("Début de " + clean + " (fichier de lancement : " + launchFileName + ")");
		logVersion();
		if (sessionHeader != null) {
			try {
				sessionHeader.run();
			} catch (RuntimeException e) {
				LOG.log(Level.WARNING, "Rappel de l'environnement impossible", e);
			}
		}
	}

	/** Ferme le fichier de la session en cours et revient au fichier de lancement. */
	public static synchronized void endSession() {
		if (sessionLabel == null) {
			return;
		}
		String label = sessionLabel;
		LOG.info("Fin de " + label);
		SWITCH.setTarget(launchHandler);
		sessionHandler.close();
		sessionHandler = null;
		sessionLabel = null;
		LOG.info("Fermeture de " + label);
	}

	private static FileHandler openFile(String label) {
		String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
		String pattern = new File(logDir, PREFIX + stamp + "_" + label + "_%g.log").getAbsolutePath().replace('\\', '/');
		try {
			FileHandler file = new FileHandler(pattern, MAX_FILE_SIZE, MAX_FILES, false);
			file.setEncoding("UTF-8");
			file.setLevel(Level.ALL);
			file.setFormatter(FORMATTER);
			lastOpenedName = new File(pattern.replace("%g", "0")).getName();
			return file;
		} catch (IOException | SecurityException e) {
			LOG.log(Level.SEVERE, "Fichier de log impossible a creer (" + pattern + ")", e);
			return null;
		}
	}

	/**
	 * Handler unique du logger racine : transmet chaque ligne au fichier actif (lancement ou session).
	 * Le changement de fichier se fait sous le meme verrou que l'ecriture : aucune ligne perdue ni doublee.
	 */
	static final class SwitchHandler extends Handler {

		private Handler target;

		synchronized void setTarget(Handler handler) {
			target = handler;
		}

		@Override
		public synchronized void publish(LogRecord record) {
			if (target != null && isLoggable(record)) {
				target.publish(record);
			}
		}

		@Override
		public synchronized void flush() {
			if (target != null) {
				target.flush();
			}
		}

		@Override
		public synchronized void close() {
			if (sessionHandler != null) {
				sessionHandler.close();
			}
			if (launchHandler != null) {
				launchHandler.close();
			}
		}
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
