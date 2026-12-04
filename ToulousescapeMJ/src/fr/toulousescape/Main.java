package fr.toulousescape;

import fr.toulousescape.ui.AudioOutputUI;
import fr.toulousescape.ui.EnigmesPanel;
import fr.toulousescape.ui.IndicesPanel;
import fr.toulousescape.ui.LoadConfig;
import fr.toulousescape.ui.LoadProperties;
import fr.toulousescape.ui.MainView;
import fr.toulousescape.ui.ManageSalleDialog;
import fr.toulousescape.ui.RoomPanel;
import fr.toulousescape.ui.RoomView;
import fr.toulousescape.util.Chrono;
import fr.toulousescape.util.IndiceManager;
import fr.toulousescape.util.LogSetup;
import fr.toulousescape.util.Salle;
import fr.toulousescape.util.SallesProperties;
import fr.toulousescape.util.Session;
import java.awt.DisplayMode;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.HeadlessException;
import java.util.Properties;
import java.util.logging.Logger;

public class Main {

	private static final Logger LOG = Logger.getLogger(Main.class.getName());

	public static void main(String[] args) {

		// En tout premier : les logs (dossier logs/, exceptions non attrapées)
		LogSetup.init();

		//TODO créer une session à chaque démarrage du chrono
		Session session = new Session();

		LoadConfig config = new LoadConfig();

		Salle salle;
		if (config.isFirstStart() && config.getSelectedSalle() == null)
		{
			ManageSalleDialog createSalle = new ManageSalleDialog();
			createSalle.setModal(true);
			createSalle.openAsCreate();
			salle = createSalle.getCreatedSalle();
			config.setSelectedSalle(salle.getPseudo());
			config.setFirstStart(false);
		}
		else
		{
			LoadProperties properties = new LoadProperties(config.getSelectedSalle());
			salle = properties.getSalle();
		}
		
		Properties p = salle.getProperties();
		LOG.info("Salle chargée : " + salle.getPseudo() + " (" + salle.getName() + ")");
		Chrono chrono = new Chrono(Integer.parseInt(p.getProperty(SallesProperties.EXTRA_TIME,"0")));
		String outputMusic = p.getProperty(SallesProperties.MUSIC_OUTPUT);
		if (outputMusic == null) {
			new AudioOutputUI(salle);
		} else {
			salle.getMusicPlayer().setCurrentOut(String.valueOf(outputMusic));
			salle.getIndicePlayer().setCurrentOut(String.valueOf(outputMusic));
		}
		RoomPanel panel1 = new RoomPanel(chrono,p);
		RoomPanel panel2 = new RoomPanel(chrono,p);

		IndiceManager manager = new IndiceManager(salle);
		manager.loadIndices();
		logEnvironment(salle, manager);
		final Salle salleForLogs = salle;
		LogSetup.setSessionHeader(() -> logEnvironment(salleForLogs, manager));

		EnigmesPanel enigmePanel = new EnigmesPanel(manager, session, salle);
		IndicesPanel indicePanel = new IndicesPanel(manager, session, salle);
		indicePanel.addListeners(panel1);
		indicePanel.addListeners(panel2);
		chrono.addTimerListener(indicePanel);
		enigmePanel.addListeners(indicePanel);

		new MainView(chrono, panel1, panel2, enigmePanel, indicePanel, session, salle);
		
		//TODO: Gérer plus de 2 ecrans
		int nbRoomView = Integer.parseInt(p.getProperty(SallesProperties.NB_ECRAN));
		if (nbRoomView == 1)
		{
			int resolution = Integer.parseInt(p.getProperty(SallesProperties.ECRAN_RESOLUTION + ".1"));
			new RoomView("Ecran 1", panel1, resolution);
		}
		else if (nbRoomView == 2)
		{
			int resolution = Integer.parseInt(p.getProperty(SallesProperties.ECRAN_RESOLUTION + ".1"));
			new RoomView("Ecran 1", panel1, resolution);
			resolution = Integer.parseInt(p.getProperty(SallesProperties.ECRAN_RESOLUTION + ".2"));
			new RoomView("Ecran 2", panel2, resolution);
		}
	}

	/** Informations de démarrage utiles pour comprendre un problème en salle. */
	private static void logEnvironment(Salle salle, IndiceManager manager) {
		Properties p = salle.getProperties();
		LOG.info("Salle " + salle.getPseudo() + " : " + manager.getAllEnigmes().size() + " énigmes, "
				+ manager.getAllIndices().size() + " indices, " + manager.getAllInteractions().size() + " interactions");
		LOG.info("Sortie audio configurée : " + p.getProperty(SallesProperties.MUSIC_OUTPUT)
				+ " | sorties disponibles : " + salle.getMusicPlayer().getOutNames());
		LOG.info("Écrans configurés : " + p.getProperty(SallesProperties.NB_ECRAN));
		try {
			GraphicsDevice[] screens = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
			for (GraphicsDevice screen : screens) {
				DisplayMode mode = screen.getDisplayMode();
				LOG.info("Écran détecté : " + screen.getIDstring() + " " + mode.getWidth() + "x" + mode.getHeight()
						+ " " + mode.getRefreshRate() + " Hz");
			}
		} catch (HeadlessException e) {
			LOG.warning("Aucun écran détecté (mode sans affichage)");
		}
	}

}
