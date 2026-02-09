package justs_js.svtt.integration.event;

import justs_js.integrationapi.api.ApiEvent;

public class STTEvent extends ApiEvent {
    public STTEvent(String eventId, String apiName, Object rawData) {
        super(eventId, apiName, rawData);
    }
}
