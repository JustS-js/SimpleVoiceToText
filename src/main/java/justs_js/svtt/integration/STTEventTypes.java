package justs_js.svtt.integration;

import justs_js.integrationapi.api.EventTypes;
import justs_js.svtt.integration.event.*;

public class STTEventTypes extends EventTypes<STTEvent> {
    public final Class<? extends STTEvent> USER_TRANSCRIPTION = register("user.transcription", STTServiceUserTranscriptionEvent.class);

    private static STTEventTypes instance;
    public static STTEventTypes getInstance() {
        if (instance == null) {
            instance = new STTEventTypes();
        }
        return instance;
    }
}
