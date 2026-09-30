package me.bestnuts.shaderlink.fabric.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformBlockWriter;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;

import java.util.Objects;
import java.util.function.Supplier;

final class ShaderLinkPlayerUniformProvider implements UniformBlockProvider {

    static final UniformBlockDefinition DEFINITION = UniformBlockDefinition.of(
            "ShaderLinkPlayer",
            new UniformField("HasPlayer", UniformFieldType.INT),
            new UniformField("BlockPosition", UniformFieldType.IVEC3),
            new UniformField("PositionOffset", UniformFieldType.VEC3),
            new UniformField("ViewRotation", UniformFieldType.VEC2),
            new UniformField("Health", UniformFieldType.FLOAT),
            new UniformField("MaxHealth", UniformFieldType.FLOAT),
            new UniformField("Absorption", UniformFieldType.FLOAT),
            new UniformField("Hunger", UniformFieldType.FLOAT),
            new UniformField("Saturation", UniformFieldType.FLOAT),
            new UniformField("Armor", UniformFieldType.FLOAT),
            new UniformField("ExperienceProgress", UniformFieldType.FLOAT),
            new UniformField("ExperienceLevel", UniformFieldType.INT),
            new UniformField("Air", UniformFieldType.INT),
            new UniformField("MaxAir", UniformFieldType.INT)
    );

    private final Supplier<PlayerUniformState> stateSupplier;

    ShaderLinkPlayerUniformProvider(Supplier<PlayerUniformState> stateSupplier) {
        this.stateSupplier = Objects.requireNonNull(stateSupplier, "stateSupplier");
    }

    @Override
    public UniformBlockDefinition definition() {
        return DEFINITION;
    }

    @Override
    public void write(UniformBlockWriter writer) {
        UniformBlockWriter target = Objects.requireNonNull(writer, "writer");
        PlayerUniformState state = Objects.requireNonNull(stateSupplier.get(), "player state");
        target.setInt("HasPlayer", state.available() ? 1 : 0);
        target.setIVec3("BlockPosition", state.blockX(), state.blockY(), state.blockZ());
        target.setVec3("PositionOffset", state.offsetX(), state.offsetY(), state.offsetZ());
        target.setVec2("ViewRotation", state.yaw(), state.pitch());
        target.setFloat("Health", state.health());
        target.setFloat("MaxHealth", state.maxHealth());
        target.setFloat("Absorption", state.absorption());
        target.setFloat("Hunger", state.hunger());
        target.setFloat("Saturation", state.saturation());
        target.setFloat("Armor", state.armor());
        target.setFloat("ExperienceProgress", state.experienceProgress());
        target.setInt("ExperienceLevel", state.experienceLevel());
        target.setInt("Air", state.air());
        target.setInt("MaxAir", state.maxAir());
    }
}
