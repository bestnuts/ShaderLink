package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;

import java.nio.ByteBuffer;
import java.util.Objects;

public record EncodedUniformBlock(
        UniformBlockDefinition definition,
        UniformBlockLayout layout,
        ByteBuffer data
) {

    public EncodedUniformBlock {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(layout, "layout");
        ByteBuffer input = Objects.requireNonNull(data, "data");
        ByteBuffer source = input.duplicate().order(input.order());
        source.position(0);
        data = source.asReadOnlyBuffer().order(source.order());

        if (!definition.equals(layout.definition())) {
            throw new IllegalArgumentException("layout does not match uniform block definition");
        }
        if (data.remaining() != layout.size()) {
            throw new IllegalArgumentException("encoded data size does not match uniform block layout");
        }
    }

    @Override
    public ByteBuffer data() {
        return data.asReadOnlyBuffer().order(data.order());
    }
}
