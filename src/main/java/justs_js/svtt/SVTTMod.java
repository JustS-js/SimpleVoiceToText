package justs_js.svtt;

import justs_js.svtt.audio.StreamSTTService;
import justs_js.svtt.config.SVTTConfigManager;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SVTTMod implements DedicatedServerModInitializer {

	public static final String MOD_ID = "svtt";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final StreamSTTService service = new StreamSTTService();
	public static MinecraftServer MC;

	@Override
	public void onInitializeServer() {
		SVTTConfigManager.loadOrCreate();
		service.init();
		if (service.isReady()) {
			LOGGER.info("Simple Voice To Text initialized successfully.");
		} else {
			LOGGER.error("Failed to initialize StreamSTTService. Simple Voice To Text was not initialized and will be disabled.");
		}
		ServerLifecycleEvents.SERVER_STARTED.register( minecraftServer -> MC = minecraftServer);
	}
}
