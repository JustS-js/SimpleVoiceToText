package justs_js.svtt.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SVTTConfig(
        String model,
        String lang,
        int threadNum
) {
    public static final Codec<SVTTConfig> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Codec.STRING.fieldOf("model").orElse("vosk-model-small-ru-0.22").forGetter(SVTTConfig::model),
                    Codec.STRING.fieldOf("lang").orElse("ru").forGetter(SVTTConfig::lang),
                    Codec.INT.fieldOf("threadNum").orElse(0).forGetter(SVTTConfig::threadNum)
            ).apply(instance, SVTTConfig::new)
    );

    public SVTTConfig() {
        this(
                "vosk-model-small-ru-0.22",
                "ru",
                0
        );
    }
}
