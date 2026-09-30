package me.bestnuts.shaderlink.fabric.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformBlockWriter;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;

import java.util.Objects;
import java.util.function.Supplier;

final class ShaderLinkCameraUniformProvider implements UniformBlockProvider {

    static final UniformBlockDefinition DEFINITION = UniformBlockDefinition.of(
            "ShaderLinkCamera",
            new UniformField("Perspective", UniformFieldType.INT),
            new UniformField("IsFirstPerson", UniformFieldType.INT),
            new UniformField("IsThirdPersonBack", UniformFieldType.INT),
            new UniformField("IsThirdPersonFront", UniformFieldType.INT)
    );

    private final Supplier<CameraPerspective> perspectiveSupplier;

    ShaderLinkCameraUniformProvider(Supplier<CameraPerspective> perspectiveSupplier) {
        this.perspectiveSupplier = Objects.requireNonNull(perspectiveSupplier, "perspectiveSupplier");
    }

    @Override
    public UniformBlockDefinition definition() {
        return DEFINITION;
    }

    @Override
    public void write(UniformBlockWriter writer) {
        UniformBlockWriter target = Objects.requireNonNull(writer, "writer");
        CameraPerspective perspective = Objects.requireNonNull(perspectiveSupplier.get(), "camera perspective");
        target.setInt("Perspective", perspective.id());
        target.setInt("IsFirstPerson", perspective == CameraPerspective.FIRST_PERSON ? 1 : 0);
        target.setInt("IsThirdPersonBack", perspective == CameraPerspective.THIRD_PERSON_BACK ? 1 : 0);
        target.setInt("IsThirdPersonFront", perspective == CameraPerspective.THIRD_PERSON_FRONT ? 1 : 0);
    }
}
