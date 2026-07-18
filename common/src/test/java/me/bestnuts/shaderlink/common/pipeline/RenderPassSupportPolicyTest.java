package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderPassSupportPolicyTest {

    @Test
    void acceptsRegisteredTypesAndRejectsDeclaredButUnavailableTypes() {
        RenderPassSupportPolicy policy = new RenderPassSupportPolicy(List.of(RenderPassType.FULLSCREEN));

        assertDoesNotThrow(() -> policy.validate(List.of(pipeline(RenderPassType.FULLSCREEN))));
        UnsupportedRenderPassTypeException exception = assertThrows(
                UnsupportedRenderPassTypeException.class,
                () -> policy.validate(List.of(pipeline(RenderPassType.ENTITY)))
        );

        assertTrue(exception.getMessage().contains("example:test"));
        assertTrue(exception.getMessage().contains("main"));
        assertTrue(exception.getMessage().contains("ENTITY"));
    }

    private ShaderPipelineDefinition pipeline(RenderPassType type) {
        return new ShaderPipelineDefinition(
                "example:test",
                List.of(new RenderPassDefinition(
                        "main",
                        type,
                        new ShaderProgramDefinition(
                                ShaderResource.parse("example:shaders/core/main.vsh"),
                                ShaderResource.parse("example:shaders/core/main.fsh")
                        ),
                        BlendMode.OPAQUE,
                        0
                ))
        );
    }
}
