package justs_js.svtt.integration;

import justs_js.integrationapi.api.ApiConfig;
import justs_js.integrationapi.api.ApiIntegration;
import justs_js.svtt.integration.event.STTEvent;

public class STTService extends ApiIntegration<STTEvent> {
    public STTService(ApiConfig config) {
        super(config, STTEventTypes.getInstance().getRegisteredClasses());
    }

    @Override
    protected void onInit() throws Exception {

    }

    @Override
    protected void connect() throws Exception {

    }

    @Override
    protected void disconnect() throws Exception {

    }

    @Override
    protected void onShutdown() throws Exception {

    }

    public void startForUser() {

    }

    public void stopForUser() {

    }

    public void addAudioForUser() {

    }
}
