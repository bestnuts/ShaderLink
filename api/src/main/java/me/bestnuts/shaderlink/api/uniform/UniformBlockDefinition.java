package me.bestnuts.shaderlink.api.uniform;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record UniformBlockDefinition(
        String name,
        List<UniformField> fields
) {

    public UniformBlockDefinition {
        name = requireName(name);
        fields = List.copyOf(Objects.requireNonNull(fields, "fields"));

        if (fields.isEmpty()) {
            throw new IllegalArgumentException("uniform block must declare at least one field");
        }

        Set<String> fieldNames = new HashSet<>();
        for (UniformField field : fields) {
            if (!fieldNames.add(field.name())) {
                throw new IllegalArgumentException("duplicate uniform field: " + field.name());
            }
        }
    }

    public static UniformBlockDefinition of(String name, UniformField... fields) {
        return new UniformBlockDefinition(name, List.of(fields));
    }

    private static String requireName(String value) {
        String name = Objects.requireNonNull(value, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return name;
    }
}
