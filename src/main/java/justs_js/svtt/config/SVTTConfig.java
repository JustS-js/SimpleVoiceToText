package justs_js.svtt.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SVTTConfig(
        String model,
        String lang,
        int threadNum,
        String socketUrl
) {
    public static final Codec<SVTTConfig> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.STRING.fieldOf("model").orElse("vosk-model-small-ru-0.22").forGetter(SVTTConfig::model),
                    Codec.STRING.fieldOf("lang").orElse("ru").forGetter(SVTTConfig::lang),
                    Codec.INT.fieldOf("threadNum").orElse(0).forGetter(SVTTConfig::threadNum),
                    Codec.STRING.fieldOf("socketUrl").orElse("localhost").forGetter(SVTTConfig::lang)
            ).apply(instance, SVTTConfig::new)
    );

    public SVTTConfig() {
        this(
                "vosk-model-small-ru-0.22",
                "ru",
                0,
                "localhost"
        );
    }
}
