package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record UniformBlockLayout(
        UniformBlockDefinition definition,
        Map<String, Integer> offsets,
        int size
) {

    public UniformBlockLayout {
        Objects.requireNonNull(definition, "definition");
        offsets = Map.copyOf(Objects.requireNonNull(offsets, "offsets"));

        if (size <= 0 || size % 16 != 0) {
            throw new IllegalArgumentException("uniform block size must be a positive multiple of 16");
        }
    }

    public static UniformBlockLayout of(UniformBlockDefinition definition) {
        UniformBlockDefinition block = Objects.requireNonNull(definition, "definition");
        Map<String, Integer> offsets = new LinkedHashMap<>();
        int cursor = 0;

        for (UniformField field : block.fields()) {
            cursor = align(cursor, alignment(field.type()));
            offsets.put(field.name(), cursor);
            cursor += size(field.type());
        }

        return new UniformBlockLayout(block, offsets, align(cursor, 16));
    }

    public int offset(String field) {
        Integer offset = offsets.get(Objects.requireNonNull(field, "field"));
        if (offset == null) {
            throw new IllegalArgumentException("Unknown uniform field: " + field);
        }
        return offset;
    }

    private static int alignment(UniformFieldType type) {
        return switch (type) {
            case FLOAT, INT -> 4;
            case VEC2, IVEC2 -> 8;
            case VEC3, IVEC3, VEC4, IVEC4, MAT4 -> 16;
        };
    }

    /** std140 sizes. A vec3 is aligned like a vec4 but only takes 12 bytes, so a scalar can follow it directly. */
    private static int size(UniformFieldType type) {
        return switch (type) {
            case FLOAT, INT -> 4;
            case VEC2, IVEC2 -> 8;
            case VEC3, IVEC3 -> 12;
            case VEC4, IVEC4 -> 16;
            case MAT4 -> 64;
        };
    }

    private static int align(int value, int alignment) {
        return (value + alignment - 1) / alignment * alignment;
    }
}
