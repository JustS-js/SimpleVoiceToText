package justs_js.svtt.integration;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import justs_js.integrationapi.api.ApiConfig;
import justs_js.integrationapi.api.ApiIntegration;
import justs_js.svtt.SVTTMod;
import justs_js.svtt.integration.event.STTEvent;
import justs_js.svtt.integration.event.STTServiceUserTranscriptionEvent;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class STTService extends ApiIntegration<STTEvent> {
    private final String socket_url;

    private STTWebSocketClient webSocketClient;

    public STTService(ApiConfig config) {
        super(config, STTEventTypes.getInstance().getRegisteredClasses());
        this.socket_url = config.getApiParams().get("socket_url");
    }

    @Override
    protected void onInit() throws Exception {
        this.webSocketClient = new STTWebSocketClient(URI.create(this.socket_url));
    }

    @Override
    protected void connect() throws Exception {
        this.webSocketClient.connect();
    }

    @Override
    protected void disconnect() throws Exception {
        this.webSocketClient.close();
    }

    @Override
    protected void onShutdown() throws Exception {}

    public void startForUser(UUID userId) {
        this.handleUserLifecycle(userId, true);
    }

    public void stopForUser(UUID userId) {
        this.handleUserLifecycle(userId, false);
    }

    public void addAudioForUser(UUID userId, byte[] data) {
        byte[] uuidBytes = userId.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocate(uuidBytes.length + data.length);
        buffer.put(uuidBytes);
        buffer.put(data);
        buffer.flip();
        try {
            this.webSocketClient.send(buffer);
        } catch (Exception e) {
            this.getConfig().getErrorHandler().onError(e, this.getContext());
        }
    }

    private void handleUserLifecycle(UUID userId, boolean online) {
        byte[] uuidBytes = userId.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocate(uuidBytes.length + 1);
        buffer.put(uuidBytes);
        buffer.put((online)?(byte) 1:(byte) 0);
        buffer.flip();
        try {
            this.webSocketClient.send(buffer);
        } catch (Exception e) {
            this.getConfig().getErrorHandler().onError(e, this.getContext());
        }
    }

    private void handleTranscription(UUID userId, String transcription) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("user_id", userId.toString());
        jsonObject.addProperty("transcription", transcription);
        STTServiceUserTranscriptionEvent event = new STTServiceUserTranscriptionEvent(
                UUID.randomUUID().toString(),
                this.getConfig().getApiName(),
                jsonObject
        );
        this.publishEvent(event);
    }

    private class STTWebSocketClient extends WebSocketClient {
        public STTWebSocketClient(URI serverUri) {
            super(serverUri);
        }
        public void onOpen(ServerHandshake handshake) {}
        public void onClose(int code, String reason, boolean remote) {}

        public void onError(Exception ex) {
            STTService.this.getConfig().getErrorHandler().onError(ex, STTService.this.getContext());
        }

        public void onMessage(String jsonMessage) {
            this.handleMessage(jsonMessage);
        }

        private void handleMessage(String jsonMessage) {
            try {
                JsonObject message = JsonParser.parseString(jsonMessage).getAsJsonObject();
                SVTTMod.LOGGER.info("Got message: {}", message.toString());
                String type = message.get("type").getAsString();
                if (type.equals("transcription")) {
                    UUID userId = UUID.fromString(message.get("userId").getAsString());
                    String transcription = message.get("result").getAsString();
                    STTService.this.handleTranscription(userId, transcription);
                }
            } catch (Exception var7) {
                STTService.this.getConfig().getErrorHandler().onError(var7, STTService.this.getContext());
            }

        }
    }
}
