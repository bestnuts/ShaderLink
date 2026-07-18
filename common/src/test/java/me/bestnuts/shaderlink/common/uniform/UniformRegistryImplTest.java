package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformBlockWriter;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UniformRegistryImplTest {

    @Test
    void registersAndRetrievesProvider() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        UniformBlockProvider provider = provider("Globals");

        registry.register(provider);

        assertSame(provider, registry.provider("Globals"));
    }

    @Test
    void rejectsDuplicateProviderNames() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        registry.register(provider("Globals"));

        assertThrows(
                IllegalStateException.class,
                () -> registry.register(provider("Globals"))
        );
    }

    @Test
    void rejectsInvalidProviders() {
        UniformRegistryImpl registry = new UniformRegistryImpl();

        assertThrows(NullPointerException.class, () -> registry.register(null));
        assertThrows(NullPointerException.class, () -> registry.register(new TestUniformBlockProvider(null)));
    }

    @Test
    void returnsImmutableSnapshot() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        registry.register(provider("Globals"));
        Collection<UniformBlockProvider> snapshot = registry.providers();

        registry.register(provider("Fog"));

        assertEquals(1, snapshot.size());
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals(2, registry.providers().size());
    }

    private static UniformBlockProvider provider(String name) {
        return new TestUniformBlockProvider(UniformBlockDefinition.of(
                name,
                new UniformField("Value", UniformFieldType.FLOAT)
        ));
    }

    private record TestUniformBlockProvider(UniformBlockDefinition definition) implements UniformBlockProvider {

        @Override
        public void write(UniformBlockWriter writer) {
            writer.setFloat("Value", 0.0F);
        }
    }
}
