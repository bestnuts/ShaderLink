package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PreparedPipelineRegistryTest {

    @Test
    void atomicallyReplacesPreparedSnapshot() {
        PreparedPipelineRegistry registry = new PreparedPipelineRegistry();
        PreparedPipeline current = prepared("example:current");
        registry.replace(List.of(current));

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.replace(List.of(prepared("example:duplicate"), prepared("example:duplicate")))
        );

        assertSame(current, registry.get("example:current"));

        registry.replace(List.of());

        assertNull(registry.get("example:current"));
    }

    private PreparedPipeline prepared(String id) {
        ShaderProgramDefinition program = new ShaderProgramDefinition(
                ShaderResource.parse("example:shaders/core/main.vsh"),
                ShaderResource.parse("example:shaders/core/main.fsh")
        );
        ShaderPipelineDefinition pipeline = new ShaderPipelineDefinition(
                id,
                List.of(new RenderPassDefinition(
                        "main",
                        RenderPassType.FULLSCREEN,
                        program,
                        BlendMode.OPAQUE,
                        0
                ))
        );
        return new PipelinePreparer(new ShaderSourceLoader(resource -> "void main() {}"))
                .prepare(List.of(pipeline))
                .getFirst();
    }
}
