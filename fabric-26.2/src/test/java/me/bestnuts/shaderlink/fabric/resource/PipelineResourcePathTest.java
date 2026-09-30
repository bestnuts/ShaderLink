package me.bestnuts.shaderlink.fabric.resource;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineResourcePathTest {

    @Test
    void convertsNestedResourcePathToPipelineId() {
        Identifier resource = Identifier.fromNamespaceAndPath(
                "example",
                "shaderlink/pipelines/post/color_grade.json"
        );

        assertTrue(PipelineResourcePath.matches(resource));
        assertEquals("example:post/color_grade", PipelineResourcePath.pipelineId(resource));
    }

    @Test
    void rejectsResourcesOutsidePipelineDirectory() {
        Identifier wrongDirectory = Identifier.fromNamespaceAndPath("example", "pipelines/main.json");
        Identifier wrongExtension = Identifier.fromNamespaceAndPath("example", "shaderlink/pipelines/main.txt");
        Identifier emptyName = Identifier.fromNamespaceAndPath("example", "shaderlink/pipelines/.json");

        assertFalse(PipelineResourcePath.matches(wrongDirectory));
        assertFalse(PipelineResourcePath.matches(wrongExtension));
        assertFalse(PipelineResourcePath.matches(emptyName));
        assertThrows(IllegalArgumentException.class, () -> PipelineResourcePath.pipelineId(wrongDirectory));
    }
}
