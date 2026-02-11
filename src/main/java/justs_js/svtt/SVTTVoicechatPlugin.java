package justs_js.svtt;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.*;
import net.minecraft.server.level.ServerPlayer;

public class SVTTVoicechatPlugin implements VoicechatPlugin {
    public static VoicechatApi voicechatApi;

    /**
     * @return the unique ID for this voice chat plugin
     */
    @Override
    public String getPluginId() {
        return SVTTMod.MOD_ID;
    }

    /**
     * Called when the voice chat initializes the plugin.
     *
     * @param api the voice chat API
     */
    @Override
    public void initialize(VoicechatApi api) {
        voicechatApi = api;
        SVTTMod.LOGGER.info("Simple Voice To Text plugin initialized!");
    }

    /**
     * Called once by the voice chat to register all events.
     *
     * @param registration the event registration
     */
    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(
                MicrophonePacketEvent.class, this::onMicPacket
        );

        // lifecycle
        registration.registerEvent(
                PlayerConnectedEvent.class, this::onPlayerConnect
        );
        registration.registerEvent(
                PlayerDisconnectedEvent.class, this::onPlayerDisconnect
        );
    }

    private void onPlayerConnect(PlayerConnectedEvent playerConnectedEvent) {
        SVTTMod.service.startForUser(
                playerConnectedEvent.getConnection().getPlayer().getUuid()
        );
    }

    private void onPlayerDisconnect(PlayerDisconnectedEvent playerConnectedEvent) {
        SVTTMod.service.stopForUser(
                playerConnectedEvent.getPlayerUuid()
        );
    }

    private void onMicPacket(MicrophonePacketEvent event) {
        VoicechatConnection senderConnection = event.getSenderConnection();
        if (senderConnection == null) {
            return;
        }

        SVTTMod.service.addAudioForUser(
                event.getSenderConnection().getPlayer().getUuid(),
                event.getPacket().getOpusEncodedData()
        );
    }

}
