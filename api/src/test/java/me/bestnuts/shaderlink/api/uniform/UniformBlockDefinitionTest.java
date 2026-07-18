package me.bestnuts.shaderlink.api.uniform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UniformBlockDefinitionTest {

    @Test
    void preservesFieldOrderInImmutableSnapshot() {
        List<UniformField> fields = new ArrayList<>(List.of(
                new UniformField("Projection", UniformFieldType.MAT4),
                new UniformField("Color", UniformFieldType.VEC4)
        ));

        UniformBlockDefinition definition = new UniformBlockDefinition("Transforms", fields);
        fields.clear();

        assertEquals(List.of("Projection", "Color"), definition.fields().stream().map(UniformField::name).toList());
        assertThrows(UnsupportedOperationException.class, () -> definition.fields().clear());
    }

    @Test
    void rejectsDuplicateFieldNames() {
        assertThrows(
                IllegalArgumentException.class,
                () -> UniformBlockDefinition.of(
                        "Transforms",
                        new UniformField("Matrix", UniformFieldType.MAT4),
                        new UniformField("Matrix", UniformFieldType.MAT4)
                )
        );
    }

    @Test
    void rejectsInvalidDefinitions() {
        assertThrows(NullPointerException.class, () -> new UniformBlockDefinition(null, List.of(
                new UniformField("Value", UniformFieldType.FLOAT)
        )));
        assertThrows(IllegalArgumentException.class, () -> new UniformBlockDefinition(" ", List.of(
                new UniformField("Value", UniformFieldType.FLOAT)
        )));
        assertThrows(NullPointerException.class, () -> new UniformBlockDefinition("Globals", null));
        assertThrows(IllegalArgumentException.class, () -> new UniformBlockDefinition("Globals", List.of()));
    }

    @Test
    void rejectsInvalidFields() {
        assertThrows(NullPointerException.class, () -> new UniformField(null, UniformFieldType.FLOAT));
        assertThrows(IllegalArgumentException.class, () -> new UniformField(" ", UniformFieldType.FLOAT));
        assertThrows(NullPointerException.class, () -> new UniformField("Value", null));
    }
}
