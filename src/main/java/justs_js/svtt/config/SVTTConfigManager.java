package justs_js.svtt.config;

import com.google.gson.*;
import com.google.gson.stream.JsonWriter;
import com.mojang.serialization.JsonOps;
import justs_js.svtt.SVTTMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class SVTTConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File configFile = FabricLoader.getInstance().getConfigDir().resolve("svtt/SVTT.json").toFile();
    private static SVTTConfig svttConfig;

    public static SVTTConfig getData() {
        if (svttConfig == null) {
            svttConfig = new SVTTConfig();
        }
        return svttConfig;
    }

    protected static JsonElement serialize() {
        return SVTTConfig.CODEC
                .encode(getData(), JsonOps.INSTANCE, JsonOps.INSTANCE.empty())
                .getOrThrow();
    }

    protected static void deserialize(JsonElement element) {
        svttConfig = SVTTConfig.CODEC.decode(JsonOps.INSTANCE, element).getOrThrow().getFirst();
    }

    public static void save() {
        JsonElement json = serialize();
        try (FileWriter w = new FileWriter(configFile)) {
            final JsonWriter jw = GSON.newJsonWriter(w);
            jw.setIndent("\t");
            GSON.toJson(json, jw);
            SVTTMod.LOGGER.info("Saved new config file.");
        } catch (IOException e) {
            SVTTMod.LOGGER.error("Error while saving:{}", e.getMessage());}
    }

    public static void loadOrCreate() {
        if (!configFile.exists()) {
            File parent = configFile.getParentFile();
            if (!(parent.exists() || parent.mkdirs())) {
                SVTTMod.LOGGER.warn("Can't create config: {}", configFile.getAbsolutePath());
                return;
            }
            save();
        } else {
            load();
        }
    }

    public static void load() {
        try (FileReader f = new FileReader(configFile)) {
            deserialize(JsonParser.parseReader(f));
        } catch (Exception e) {
            SVTTMod.LOGGER.warn("Exception occurred while reading config. ", e);
            save();
        }
    }
}
