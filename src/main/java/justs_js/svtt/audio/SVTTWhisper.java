package justs_js.svtt.audio;

import io.github.givimad.whisperjni.WhisperContext;
import io.github.givimad.whisperjni.WhisperFullParams;
import io.github.givimad.whisperjni.WhisperJNI;
import justs_js.svtt.SVTTMod;
import justs_js.svtt.config.SVTTConfigManager;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

import java.io.*;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class SVTTWhisper implements STTService {
    private static final Path modelPath = FabricLoader.getInstance().getConfigDir().resolve("svtt");
    private WhisperJNI whisper;
    private WhisperContext context;
    private static final String BLANK = " [BLANK_AUDIO]";

    public boolean init(String modelName) {
        try {
            WhisperJNI.loadLibrary();
            whisper = new WhisperJNI();

            if (context != null)
                context.close();
            context = whisper.init(getOrDownloadModel(modelName));
            return true;
        } catch (IOException e) {
            SVTTMod.LOGGER.error("Could not initialize Whisper: {}", e.toString());
        }
        return false;
    }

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

        float[] audioSamples = ConvertShort48kToFloat16k(audioData);
        float[] paddedSamples = new float[audioSamples.length + 16000];
        System.arraycopy(audioSamples, 0, paddedSamples, 8000, audioSamples.length);

        var params = new WhisperFullParams();
        params.language = SVTTConfigManager.getData().lang();
        params.translate = false;
        params.singleSegment = true;
        params.nThreads = 8;
        int resultTranscription = whisper.full(context, params, paddedSamples, audioSamples.length);

        if (resultTranscription != 0) {
            SVTTMod.LOGGER.warn("Transcription failed with code {}", resultTranscription);
            return null;
        }

        int numberOfSegments = whisper
                .fullNSegments(context);
        StringBuilder completeText = new StringBuilder();

        for (int i = 0; i < numberOfSegments; i++) {
            String segmentText = whisper
                    .fullGetSegmentText(context, i);
            completeText.append(segmentText);
        }
        String textOutput = completeText.toString();

        if (textOutput.contains(BLANK))
            textOutput = textOutput.replace(BLANK, "");

        return textOutput;
    }

    public static float[] ConvertShort48kToFloat16k(short[] input)
    {
        if (input == null || input.length == 0)
            return new float[]{};

        float[] float48k = new float[input.length];
        for (int i = 0; i < input.length; i++)
        {
            float48k[i] = input[i] / 32768.0f;
        }

        return Resample(float48k, 48000, 16000);
    }

    private static float[] Resample(float[] input, int inputRate, int outputRate)
    {
        double ratio = (double)outputRate / inputRate;
        int outputLength = (int)Math.rint(input.length * ratio);
        float[] output = new float[outputLength];

        for (int i = 0; i < outputLength; i++)
        {
            double inputIndex = i / ratio;
            int index = (int)Math.floor(inputIndex);
            double fraction = inputIndex - index;

            if (index >= 0 && index < input.length - 1)
            {
                output[i] = (float)(input[index] * (1 - fraction) + input[index + 1] * fraction);
            }
            else if (index < input.length)
            {
                output[i] = input[index];
            }
        }

        return output;
    }

    public static float[] ConvertShort48kToFloat16k2(short[] input)
    {
        if (input == null || input.length == 0)
            return new float[]{};

        // Рассчитываем размер выходного массива
        float resampleRation = (float) 1 / 3;
        int outputLength = (int)Math.round((float) input.length / resampleRation);
        float[] output = new float[outputLength];

        // Простое линейное ресемплирование
        for (int i = 0; i < outputLength; i++)
        {
            // Находим соответствующую позицию во входном массиве
            double inputIndex = i / resampleRation;
            int index1 = (int)Math.floor(inputIndex);
            int index2 = Math.min(index1 + 1, input.length - 1);

            // Линейная интерполяция
            double t = inputIndex - index1;

            if (index1 >= 0 && index1 < input.length && index2 < input.length)
            {
                double sample1 = input[index1];
                double sample2 = input[index2];
                double interpolated = sample1 + (sample2 - sample1) * t;

                // Конвертируем из short в float и нормализуем
                output[i] = (float)(interpolated / 32768.0);
            }
            else if (index1 < input.length)
            {
                output[i] = (float)(input[index1] / 32768.0);
            }
        }

        return output;
    }

    public void close() {}

    public static Path getOrDownloadModel(String modelName) {
        Path result = modelPath.resolve(modelName + ".bin");
        if (Files.exists(result)) {
            return result;
        }

        try {
            SVTTMod.LOGGER.info("Downloading whisper model {}...", modelName);
            File download = new File(result.toUri());
            FileUtils.copyURLToFile(URI.create("https://huggingface.co/ggerganov/whisper.cpp/resolve/main/" + modelName + ".bin").toURL(), download);
            if (download.exists()) {
                SVTTMod.LOGGER.info("Download was successful!");
            } else {
                SVTTMod.LOGGER.error("Failed to download, check for a mod update! (Downloaded bin file does not exist)");
            }
        } catch (IOException e) {
            SVTTMod.LOGGER.error("Failed to download: {}", e.getMessage());
        }
        return result;
    }
}
