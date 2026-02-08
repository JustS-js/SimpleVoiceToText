package justs_js.svtt.audio;

public interface STTService {

    boolean init(String model);

    String speechToText(short[] audioData);

    void close();
}
