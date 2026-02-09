package justs_js.svtt.integration;

import justs_js.integrationapi.api.EventTypes;
import justs_js.svtt.integration.event.STTEvent;

public class STTEventTypes extends EventTypes<STTEvent> {
    public final Class<? extends STTEvent> INTEGRATION_REFRESH_TOKEN = register("integration.refresh_token", TwitchIntegrationRefreshTokenEvent.class);
    public final Class<? extends STTEvent> CHANNEL_CHAT_MESSAGE = register("channel.chat.message", TwitchChatMessageEvent.class);
    public final Class<? extends STTEvent> CHANNEL_CHANNEL_POINTS_CUSTOM_REWARD_REDEMPTION_ADD = register("channel.channel_points_custom_reward_redemption.add", TwitchChannelPointsRewardRedemptionEventAdd.class);

    private static STTEventTypes instance;
    public static STTEventTypes getInstance() {
        if (instance == null) {
            instance = new STTEventTypes();
        }
        return instance;
    }
}
