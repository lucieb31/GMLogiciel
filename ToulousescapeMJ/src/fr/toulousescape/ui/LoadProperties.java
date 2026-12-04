package fr.toulousescape.ui;

import java.util.logging.Level;
import java.util.logging.Logger;

import fr.toulousescape.util.PropertiesFiles;
import fr.toulousescape.util.ResourcePaths;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;

import fr.toulousescape.util.Salle;
import fr.toulousescape.util.SallesProperties;

public class LoadProperties extends JDialog {

	private static final Logger LOG = Logger.getLogger(LoadProperties.class.getName());
	private static final long serialVersionUID = 1774246272215109108L;

	private JComboBox<String> sallesName;

	private JPanel chooseSallePanel;

	private Salle salle;

	private static final String Atelier = "Atelier du musicien";

	private Map<String, File> allFiles;
	
	public LoadProperties(String fileName) {
		allFiles = new HashMap<>();
		
		try {
			loadAllPropertiesFiles(fileName);
			
			//Recherche d'uns salle déjà chargé une première fois
			for (File file : allFiles.values())
			{
				Properties props = PropertiesFiles.load(file);
				boolean firstStart = Boolean.parseBoolean(props.getProperty(SallesProperties.FIRST_START));
				
				if (!firstStart)
				{
					salle = new Salle(fileName, props, file);
					return;
				}
			}
		} catch (Exception e) {
			LOG.log(Level.SEVERE, "Chargement de la salle " + fileName + " impossible", e);
		}

		chooseSallePanel = new JPanel(new FlowLayout());

		add(chooseSallePanel);

		initButtons();

		setModal(true);
		pack();
		setLocationRelativeTo(null);
		setVisible(true);
	}

	private void initButtons() {
		JButton valid = new JButton("Valider");

		valid.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				try {
					String salleName = (String) sallesName.getSelectedItem();
					File file = allFiles.get(salleName);
					Properties p = PropertiesFiles.load(file);
					p.setProperty(SallesProperties.FIRST_START, String.valueOf(false));
					PropertiesFiles.store(p, file, null);

					salle = new Salle(salleName, p, file);
					dispose();
				} catch (Exception e1) {
					LOG.log(Level.SEVERE, "Chargement de la salle choisie impossible", e1);
				}
			}
		});

		chooseSallePanel.add(valid);
	}


	public Salle getSalle() {
		return salle;
	}

	private void loadAllPropertiesFiles(String fileName) throws Exception {
		// load atelier file
		File file = new File(ResourcePaths.ROOT + fileName + ".properties");
		allFiles.put(Atelier, file);

//		// load dame rouge file
//		file = new File("resources\\" + SallesProperties.DAME_ROUGE + ".properties");
//		allFiles.put(DameRouge, file);
//
//		// load black circus file
//		file = new File("resources\\" + SallesProperties.CIRQUE + ".properties");
//		allFiles.put(Cirque, file);
	}
}
