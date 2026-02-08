package justs_js.svtt.audio;

import justs_js.svtt.SVTTMod;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.*;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class SVTTVosk implements STTService {
    private static final Path modelPath = FabricLoader.getInstance().getConfigDir().resolve("svtt");
    private Model model;
    private Recognizer recognizer;

    public boolean init(String modelName) {
        try {
            model = new Model(getOrDownloadModel(modelName));
            recognizer = new Recognizer(model, 48000.0f);
            return true;
        } catch (IOException e) {
            SVTTMod.LOGGER.error("Could not initialize Vosk: {}", e.toString());
        }
        return false;
    }

//    public String speechToText(short[] audioData) {
//        if (recognizer.acceptWaveForm(audioData, audioData.length)) {
//            return recognizer.getResult();
//        } else {
//            return recognizer.getPartialResult();
//        }
//    }

    public synchronized String speechToText(short[] audioData) {
        if (audioData == null || audioData.length == 0) {
            SVTTMod.LOGGER.warn("Empty audio data received");
            return "{\"text\":\"\"}";
        }

        SVTTMod.LOGGER.info("Processing {} audio samples", audioData.length);

        float sum = 0;
        for (short sample : audioData) {
            sum += Math.abs(sample);
        }
        float avgLevel = sum / audioData.length;
        SVTTMod.LOGGER.info("Average audio level: {}", avgLevel);

        if (avgLevel < 10) {
            SVTTMod.LOGGER.warn("Audio level too low, check microphone");
        }

        recognizer.reset();
        boolean accepted = recognizer.acceptWaveForm(audioData, audioData.length);

        String result;
        if (accepted) {
            result = recognizer.getResult();
        } else {
            result =  recognizer.getPartialResult();
        }
        try {
            result = new String(result.getBytes("Windows-1251"), StandardCharsets.UTF_8);
        } catch (Exception e) {
            SVTTMod.LOGGER.error(e.getMessage());
        }
        SVTTMod.LOGGER.info("Recognized: {}", result);
        return result;
    }

    public void close() {
        recognizer.close();
    }

    public static String getOrDownloadModel(String modelName) {
        String path = "";
        try {
            File file = new File(modelPath+"\\"+modelName);
            path = new File(modelPath+"\\"+modelName).getAbsoluteFile().toString();
            if (!file.exists()) {
                SVTTMod.LOGGER.info("Downloading vosk model {}...", modelName);
                File download = new File("vosk.zip");
                FileUtils.copyURLToFile(URI.create("https://alphacephei.com/vosk/models/" + modelName + ".zip").toURL(), download);
                if (download.exists()) {
                    unzip(download.getAbsoluteFile().toPath(), Charset.defaultCharset());
                } else
                    SVTTMod.LOGGER.error("Failed to download, check for a mod update! (Downloaded zip file does not exist)");
                boolean finishedDeletion = download.delete();
                if (!finishedDeletion) {
                    SVTTMod.LOGGER.error("Failed to delete temporary Vosk file!");
                } else {
                    SVTTMod.LOGGER.info("Download complete, loading Vosk...");
                }
            }
        } catch (IOException e) {
            SVTTMod.LOGGER.error("Failed to download: {}", e.getMessage());
        }
        return path;
    }

    private static void unzip(Path path, Charset charset) throws IOException {
        try (ZipFile zipFile = new ZipFile(path.toFile(), ZipFile.OPEN_READ, charset)) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                Path entryPath = modelPath.resolve(entry.getName());
                if (entryPath.normalize().startsWith(modelPath.normalize())) {
                    if (entry.isDirectory()) {
                        Files.createDirectories(entryPath);
                    } else {
                        Files.createDirectories(entryPath.getParent());
                        try (InputStream in = zipFile.getInputStream(entry)) {
                            try (OutputStream out = new FileOutputStream(entryPath.toFile())) {
                                IOUtils.copy(in, out);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            SVTTMod.LOGGER.error("Failed to unzip file: {}", e.getMessage());
        }
    }
}
