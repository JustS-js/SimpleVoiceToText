package justs_js.svtt.integration.event;

import com.google.gson.JsonObject;

import java.util.UUID;

public class STTServiceUserTranscriptionEvent extends STTEvent {

    private final UUID userId;
    private final String transcription;

    public STTServiceUserTranscriptionEvent(String eventId, String apiName, JsonObject rawData) {
        super(eventId, apiName, rawData);
        this.userId = UUID.fromString(rawData.get("user_id").getAsString());
        this.transcription = rawData.get("transcription").getAsString();
    }

    public UUID getUserId() {
        return this.userId;
    }

    public String getTranscription() {
        return this.transcription;
    }
}
