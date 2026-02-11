package justs_js.svtt;

import justs_js.integrationapi.api.ApiConfig;
import justs_js.integrationapi.api.ApiContext;
import justs_js.integrationapi.api.ErrorHandler;
import justs_js.svtt.config.SVTTConfigManager;
import justs_js.svtt.integration.STTEventTypes;
import justs_js.svtt.integration.STTService;
import justs_js.svtt.integration.event.STTServiceUserTranscriptionEvent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public class SVTTMod implements ModInitializer {

	public static final String MOD_ID = "svtt";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static MinecraftServer MC;
	public static STTService service;

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register( minecraftServer -> {
			MC = minecraftServer;
			SVTTMod.service.start();
			for (ServerPlayer player : SVTTMod.MC.getPlayerList().getPlayers()) {
				SVTTMod.service.startForUser(player.getUUID());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register( minecraftServer -> {
			MC = null;
			SVTTMod.service.stop();
		});
		SVTTConfigManager.loadOrCreate();

		ApiConfig.Builder configBuilder = new ApiConfig.Builder();
		service = new STTService(
				configBuilder
						.enableEvent(STTEventTypes.getInstance().USER_TRANSCRIPTION)
						.withApiName("STT-API")
						.withApiParam("socket_url", SVTTConfigManager.getData().socketUrl())
						.withErrorHandler(
								new ErrorHandler() {
									@Override
									public void onError(Throwable throwable, ApiContext apiContext) {
										LOGGER.error("STT Service Error: {}", throwable.getMessage());
									}
								}
						)
						.build()
		);

		service.subscribe(
				STTEventTypes.getInstance().USER_TRANSCRIPTION,
				(event) -> {
					UUID userId = ((STTServiceUserTranscriptionEvent)event).getUserId();
					String transcription = ((STTServiceUserTranscriptionEvent)event).getTranscription();
					ServerPlayer player = MC.getPlayerList().getPlayer(userId);
					MC.execute(() -> MC.getPlayerList().broadcastSystemMessage(
                            Component.literal(player.getPlainTextName() + transcription),
                            false
                    ));
				}
		);
		LOGGER.info("Simple Voice To Text initialized successfully.");
	}
}
