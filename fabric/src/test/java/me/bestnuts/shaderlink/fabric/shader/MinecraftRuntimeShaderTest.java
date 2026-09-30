package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftRuntimeShaderTest {

    @Test
    void createsStableIdentifierForSameStageAndSource() {
        MinecraftRuntimeShader first = MinecraftRuntimeShader.create(ShaderType.VERTEX, "void main() {}", 3);
        MinecraftRuntimeShader second = MinecraftRuntimeShader.create(ShaderType.VERTEX, "void main() {}", 3);

        assertEquals(first.identifier(), second.identifier());
        assertEquals(first.source(), second.source());
    }

    @Test
    void changesIdentifierWhenSourceChanges() {
        MinecraftRuntimeShader first = MinecraftRuntimeShader.create(ShaderType.FRAGMENT, "void main() {}", 3);
        MinecraftRuntimeShader second = MinecraftRuntimeShader.create(ShaderType.FRAGMENT, "void main() { }", 3);

        assertNotEquals(first.identifier(), second.identifier());
    }

    @Test
    void separatesVertexAndFragmentCacheEntries() {
        MinecraftRuntimeShader vertex = MinecraftRuntimeShader.create(ShaderType.VERTEX, "void main() {}", 3);
        MinecraftRuntimeShader fragment = MinecraftRuntimeShader.create(ShaderType.FRAGMENT, "void main() {}", 3);

        assertNotEquals(vertex.identifier(), fragment.identifier());
        assertTrue(vertex.identifier().toString().endsWith("/vertex"));
        assertTrue(fragment.identifier().toString().endsWith("/fragment"));
    }

    @Test
    void separatesReloadGenerations() {
        MinecraftRuntimeShader previous = MinecraftRuntimeShader.create(ShaderType.VERTEX, "void main() {}", 3);
        MinecraftRuntimeShader current = MinecraftRuntimeShader.create(ShaderType.VERTEX, "void main() {}", 4);

        assertNotEquals(previous.identifier(), current.identifier());
    }
}
