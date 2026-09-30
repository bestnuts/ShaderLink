package me.bestnuts.shaderlink.fabric.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformBlockWriter;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;

import java.util.Objects;
import java.util.function.Supplier;

final class ShaderLinkWorldUniformProvider implements UniformBlockProvider {

    static final UniformBlockDefinition DEFINITION = UniformBlockDefinition.of(
            "ShaderLinkWorld",
            new UniformField("HasWorld", UniformFieldType.INT),
            new UniformField("DayTimeTicks", UniformFieldType.INT),
            new UniformField("Day", UniformFieldType.INT),
            new UniformField("DayTime", UniformFieldType.FLOAT),
            new UniformField("DeltaTicks", UniformFieldType.FLOAT),
            new UniformField("RainLevel", UniformFieldType.FLOAT),
            new UniformField("ThunderLevel", UniformFieldType.FLOAT),
            new UniformField("SkyDarken", UniformFieldType.INT)
    );

    private final Supplier<WorldUniformState> stateSupplier;

    ShaderLinkWorldUniformProvider(Supplier<WorldUniformState> stateSupplier) {
        this.stateSupplier = Objects.requireNonNull(stateSupplier, "stateSupplier");
    }

    @Override
    public UniformBlockDefinition definition() {
        return DEFINITION;
    }

    @Override
    public void write(UniformBlockWriter writer) {
        UniformBlockWriter target = Objects.requireNonNull(writer, "writer");
        WorldUniformState state = Objects.requireNonNull(stateSupplier.get(), "world state");
        target.setInt("HasWorld", state.available() ? 1 : 0);
        target.setInt("DayTimeTicks", state.dayTimeTicks());
        target.setInt("Day", state.day());
        target.setFloat("DayTime", state.dayTime());
        target.setFloat("DeltaTicks", state.deltaTicks());
        target.setFloat("RainLevel", state.rainLevel());
        target.setFloat("ThunderLevel", state.thunderLevel());
        target.setInt("SkyDarken", state.skyDarken());
    }
}
