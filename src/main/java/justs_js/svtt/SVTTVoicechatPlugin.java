package justs_js.svtt;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.*;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import justs_js.svtt.audio.StreamSTTService;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

public class SVTTVoicechatPlugin implements VoicechatPlugin {
    public static VoicechatApi voicechatApi;
    @Nullable
    public static VoicechatServerApi voicechatServerApi;
    @Nullable
    private OpusDecoder decoder;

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
        SVTTMod.LOGGER.info("Simple VoiceTo Text plugin initialized!");
    }

    /**
     * Called once by the voice chat to register all events.
     *
     * @param registration the event registration
     */
    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(
                VoicechatServerStartedEvent.class, this::onServerStarted
        );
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
        StreamSTTService.StreamSTTSession session = SVTTMod.service.createUserSession(
                playerConnectedEvent.getConnection().getPlayer().getUuid()
        );
        session.addCallback(
                (uuid, text) -> {
                    SVTTMod.MC.execute(() ->{
                        SVTTMod.MC.getPlayerList().getPlayer(uuid).sendSystemMessage(Component.literal(text));
                    });
                }
        );
        SVTTMod.service.startForUser(
                playerConnectedEvent.getConnection().getPlayer().getUuid()
        );
    }

    private void onPlayerDisconnect(PlayerDisconnectedEvent playerConnectedEvent) {
        SVTTMod.service.stopForUser(
                playerConnectedEvent.getPlayerUuid()
        );
    }

    private void onServerStarted(VoicechatServerStartedEvent event) {
        voicechatServerApi = event.getVoicechat();
    }

    private void onMicPacket(MicrophonePacketEvent event) {
        VoicechatConnection senderConnection = event.getSenderConnection();
        if (senderConnection == null) {
            return;
        }

        if (decoder == null) {
            decoder = event.getVoicechat().createDecoder();
        }
        decoder.resetState();

        SVTTMod.service.addAudioForUser(
                event.getSenderConnection().getPlayer().getUuid(),
                decoder.decode(event.getPacket().getOpusEncodedData())
        );
    }

}
