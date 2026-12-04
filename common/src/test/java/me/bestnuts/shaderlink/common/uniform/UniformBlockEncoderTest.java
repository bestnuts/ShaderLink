package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformBlockWriter;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UniformBlockEncoderTest {

    private static final UniformBlockDefinition DEFINITION = new UniformBlockDefinition(
            "TestBlock",
            java.util.List.of(
                    new UniformField("Scalar", UniformFieldType.FLOAT),
                    new UniformField("Pair", UniformFieldType.IVEC2),
                    new UniformField("Direction", UniformFieldType.VEC3),
                    new UniformField("Index", UniformFieldType.INT),
                    new UniformField("Matrix", UniformFieldType.MAT4)
            )
    );

    @Test
    void calculatesMinecraftCompatibleStd140Layout() {
        UniformBlockLayout layout = UniformBlockLayout.of(DEFINITION);

        assertEquals(0, layout.offset("Scalar"));
        assertEquals(8, layout.offset("Pair"));
        assertEquals(16, layout.offset("Direction"));
        // Like Minecraft's Std140SizeCalculator, a vec3 is aligned to 16 bytes but takes only 12.
        assertEquals(28, layout.offset("Index"));
        assertEquals(32, layout.offset("Matrix"));
        assertEquals(96, layout.size());
    }

    @Test
    void encodesEveryFieldAtItsStd140Offset() {
        float[] matrix = new float[16];
        for (int index = 0; index < matrix.length; index++) {
            matrix[index] = index + 1;
        }
        UniformBlockProvider provider = provider(writer -> {
            writer.setFloat("Scalar", 1.5F);
            writer.setIVec2("Pair", 2, 3);
            writer.setVec3("Direction", 4.0F, 5.0F, 6.0F);
            writer.setInt("Index", 7);
            writer.setMat4("Matrix", matrix);
        });

        ByteBuffer data = new UniformBlockEncoder().encode(provider).data().order(ByteOrder.nativeOrder());

        assertEquals(1.5F, data.getFloat(0));
        assertEquals(2, data.getInt(8));
        assertEquals(3, data.getInt(12));
        assertEquals(4.0F, data.getFloat(16));
        assertEquals(6.0F, data.getFloat(24));
        assertEquals(7, data.getInt(28));
        assertEquals(1.0F, data.getFloat(32));
        assertEquals(16.0F, data.getFloat(92));
    }

    @Test
    void rejectsMissingDuplicateAndWrongTypeWrites() {
        UniformBlockEncoder encoder = new UniformBlockEncoder();

        assertThrows(IllegalStateException.class, () -> encoder.encode(provider(writer -> {
        })));
        assertThrows(IllegalStateException.class, () -> encoder.encode(provider(writer -> {
            writeRequiredFields(writer);
            writer.setFloat("Scalar", 2.0F);
        })));
        assertThrows(IllegalArgumentException.class, () -> encoder.encode(provider(writer -> {
            writer.setInt("Scalar", 1);
        })));
        assertThrows(IllegalArgumentException.class, () -> encoder.encode(provider(writer -> {
            writer.setFloat("Unknown", 1.0F);
        })));
    }

    private UniformBlockProvider provider(java.util.function.Consumer<UniformBlockWriter> values) {
        return new UniformBlockProvider() {
            @Override
            public UniformBlockDefinition definition() {
                return DEFINITION;
            }

            @Override
            public void write(UniformBlockWriter writer) {
                values.accept(writer);
            }
        };
    }

    private void writeRequiredFields(UniformBlockWriter writer) {
        writer.setFloat("Scalar", 1.0F);
        writer.setIVec2("Pair", 1, 2);
        writer.setVec3("Direction", 1.0F, 2.0F, 3.0F);
        writer.setInt("Index", 1);
        writer.setMat4("Matrix", new float[16]);
    }
}
