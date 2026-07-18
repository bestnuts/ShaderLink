package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformBlockWriter;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class UniformBlockEncoder {

    public EncodedUniformBlock encode(UniformBlockProvider provider) {
        UniformBlockProvider uniformProvider = Objects.requireNonNull(provider, "provider");
        UniformBlockDefinition definition = Objects.requireNonNull(
                uniformProvider.definition(),
                "provider definition"
        );
        UniformBlockLayout layout = UniformBlockLayout.of(definition);
        ByteBuffer data = ByteBuffer.allocateDirect(layout.size()).order(ByteOrder.nativeOrder());
        Writer writer = new Writer(definition, layout, data);

        uniformProvider.write(writer);
        writer.verifyComplete();
        data.position(0);
        data.limit(layout.size());
        return new EncodedUniformBlock(definition, layout, data);
    }

    private static final class Writer implements UniformBlockWriter {

        private final Map<String, UniformField> fields;
        private final UniformBlockLayout layout;
        private final ByteBuffer data;
        private final Set<String> writtenFields = new HashSet<>();

        private Writer(UniformBlockDefinition definition, UniformBlockLayout layout, ByteBuffer data) {
            this.fields = new HashMap<>();
            definition.fields().forEach(field -> fields.put(field.name(), field));
            this.layout = layout;
            this.data = data;
        }

        @Override
        public void setFloat(String field, float value) {
            data.putFloat(offset(field, UniformFieldType.FLOAT), value);
        }

        @Override
        public void setInt(String field, int value) {
            data.putInt(offset(field, UniformFieldType.INT), value);
        }

        @Override
        public void setVec2(String field, float x, float y) {
            int offset = offset(field, UniformFieldType.VEC2);
            data.putFloat(offset, x).putFloat(offset + 4, y);
        }

        @Override
        public void setIVec2(String field, int x, int y) {
            int offset = offset(field, UniformFieldType.IVEC2);
            data.putInt(offset, x).putInt(offset + 4, y);
        }

        @Override
        public void setVec3(String field, float x, float y, float z) {
            int offset = offset(field, UniformFieldType.VEC3);
            data.putFloat(offset, x).putFloat(offset + 4, y).putFloat(offset + 8, z);
        }

        @Override
        public void setIVec3(String field, int x, int y, int z) {
            int offset = offset(field, UniformFieldType.IVEC3);
            data.putInt(offset, x).putInt(offset + 4, y).putInt(offset + 8, z);
        }

        @Override
        public void setVec4(String field, float x, float y, float z, float w) {
            int offset = offset(field, UniformFieldType.VEC4);
            data.putFloat(offset, x)
                    .putFloat(offset + 4, y)
                    .putFloat(offset + 8, z)
                    .putFloat(offset + 12, w);
        }

        @Override
        public void setIVec4(String field, int x, int y, int z, int w) {
            int offset = offset(field, UniformFieldType.IVEC4);
            data.putInt(offset, x)
                    .putInt(offset + 4, y)
                    .putInt(offset + 8, z)
                    .putInt(offset + 12, w);
        }

        @Override
        public void setMat4(String field, float[] columnMajorValues) {
            float[] values = Objects.requireNonNull(columnMajorValues, "columnMajorValues");
            if (values.length != 16) {
                throw new IllegalArgumentException("mat4 requires 16 column-major values");
            }

            int offset = offset(field, UniformFieldType.MAT4);
            for (int index = 0; index < values.length; index++) {
                data.putFloat(offset + index * Float.BYTES, values[index]);
            }
        }

        private int offset(String name, UniformFieldType type) {
            String fieldName = Objects.requireNonNull(name, "field");
            UniformField field = fields.get(fieldName);
            if (field == null) {
                throw new IllegalArgumentException("Unknown uniform field: " + fieldName);
            }
            if (field.type() != type) {
                throw new IllegalArgumentException(
                        "Uniform field " + fieldName + " expects " + field.type() + " but received " + type
                );
            }
            if (!writtenFields.add(fieldName)) {
                throw new IllegalStateException("Uniform field already written: " + fieldName);
            }
            return layout.offset(fieldName);
        }

        private void verifyComplete() {
            for (String field : fields.keySet()) {
                if (!writtenFields.contains(field)) {
                    throw new IllegalStateException("Uniform field was not written: " + field);
                }
            }
        }
    }
}
