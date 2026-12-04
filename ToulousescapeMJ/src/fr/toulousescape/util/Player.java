package fr.toulousescape.util;

import java.util.logging.Level;
import java.util.logging.Logger;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.Mixer.Info;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;

import javazoom.spi.mpeg.sampled.file.MpegAudioFileReader;

public class Player {

	private static final Logger LOG = Logger.getLogger(Player.class.getName());

	private Map<String,Info> _audioOut;

	private String _currentOut;
	
	private boolean _pause;
	
	private byte[] _currentRead;
	
	private ArrayList<SourceDataLine> lines;
	
	public Player() {
		Info[] audioOut = AudioSystem.getMixerInfo();
		_audioOut = new HashMap<>();
		for (Info audioInfo :  audioOut) {
			if (!audioInfo.getDescription().equals("Port Mixer")
					&& !_audioOut.containsKey(audioInfo.getName())
					&& !audioInfo.getName().contains("Micro"))
			{
				_audioOut.put(audioInfo.getName(), audioInfo);
			}
		}
		lines = new ArrayList();
	}

	public Map<String,Info> getAudioOutList() {
		return _audioOut;
	}
	
	public Set<String> getOutNames() {
		return _audioOut.keySet();
	}

	public void setCurrentOut(String out) {
		_currentOut = out;
	}

	public void play(String url) {
		long startMs = System.currentTimeMillis();
		LOG.info("Lecture : " + url + " (sortie " + _currentOut + ")");
		try {
			
			Mixer mixer = AudioSystem.getMixer(_audioOut.get(_currentOut));
			mixer.open();
			
			MpegAudioFileReader mp = new MpegAudioFileReader();
			AudioInputStream audioFileFormat = mp.getAudioInputStream(new File(ResourcePaths.ROOT + url));
			AudioFormat format = audioFileFormat.getFormat();
			AudioInputStream audioInputStream = AudioSystem
					.getAudioInputStream(
							new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, format.getSampleRate(), 16,
									format.getChannels(), format.getChannels() * 2, format.getSampleRate(), false),
							audioFileFormat);
			AudioFormat audioFormat = audioInputStream.getFormat();
			javax.sound.sampled.DataLine.Info info = new DataLine.Info(SourceDataLine.class, audioFormat);
			SourceDataLine line = (SourceDataLine) mixer.getLine(info);
			
//			FloatControl control = (FloatControl) line
//            .getControl(FloatControl.Type.BALANCE);
			
			if (line.isControlSupported(BooleanControl.Type.MUTE)) {
//	            muteControl = (BooleanControl) line
//	                    .getControl(BooleanControl.Type.MUTE);
			}
			if (line.isControlSupported(FloatControl.Type.VOLUME)) {
//	            masterGainControl = (FloatControl) line
//	                    .getControl(FloatControl.Type.MASTER_GAIN);
			}
			if (line.isControlSupported(FloatControl.Type.PAN)) {
//	            panControl = (FloatControl) line.getControl(FloatControl.Type.PAN);
			}
			if (line.isControlSupported(FloatControl.Type.SAMPLE_RATE)) {
//	            sampleRateControl = (FloatControl) line
//	                    .getControl(FloatControl.Type.SAMPLE_RATE);

			}
			
//			System.out.println(control.getValue());
			
			line.open(audioFormat);
			line.start();
			
			lines.add(line);

			byte bytes[] = new byte[1024];
			
			
			int bytesRead = 0;
				while ((bytesRead = audioInputStream.read(bytes, 0, bytes.length)) != -1) 
			{
				line.write(bytes, 0, bytesRead);
			}

			_pause = false;
			LOG.info("Fin de lecture : " + url + " après " + (System.currentTimeMillis() - startMs) / 1000 + " s");
			
		} catch (UnsupportedAudioFileException | IOException | LineUnavailableException | IllegalArgumentException e1) {
			LOG.log(Level.SEVERE, "Lecture impossible : " + url + " (sortie " + _currentOut + ")", e1);
		}
	}
	
	public void stop()
	{
		LOG.info("Arrêt du son (" + lines.size() + " ligne(s) audio ouverte(s))");
		for (SourceDataLine line : lines) {
			line.stop();
			line.flush();
		}
		lines.clear();
	}

	public FloatControl getMasterGainControl() {
		// TODO Auto-generated method stub
		return getMasterGainControl();
	}
	
	public void pause()
	{
		LOG.fine("Pause de la musique");
		_pause = true;
	}
}
