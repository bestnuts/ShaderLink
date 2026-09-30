package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.pipeline.PreparedShaderProgram;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.common.shader.binding.ShaderSamplerBinding;
import me.bestnuts.shaderlink.common.shader.binding.ShaderUniformBlockBinding;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParticleShaderBindingPolicyTest {

    private final ParticleShaderBindingPolicy policy = new ParticleShaderBindingPolicy(
            name -> name.startsWith("ShaderLink")
    );

    @Test
    void acceptsAtlasLightmapTransformsAndCustomUniforms() {
        assertDoesNotThrow(() -> policy.validate(pass(
                List.of(
                        new ShaderSamplerBinding("Sampler0", "sampler2D"),
                        new ShaderSamplerBinding("Sampler2", "sampler2D")
                ),
                List.of(
                        new ShaderUniformBlockBinding("DynamicTransforms", "dynamic"),
                        new ShaderUniformBlockBinding("Projection", "projection"),
                        new ShaderUniformBlockBinding("Fog", "fog"),
                        new ShaderUniformBlockBinding("ShaderLinkWorld", "world")
                )
        )));
    }

    @Test
    void requiresAtlasAndRejectsFramebufferBindings() {
        assertThrows(IllegalArgumentException.class, () -> policy.validate(pass(List.of(), List.of())));
        assertThrows(IllegalArgumentException.class, () -> policy.validate(pass(
                List.of(new ShaderSamplerBinding("DepthSampler", "sampler2D")),
                List.of()
        )));
    }

    private PreparedRenderPass pass(
            List<ShaderSamplerBinding> samplers,
            List<ShaderUniformBlockBinding> uniformBlocks
    ) {
        ShaderResource vertex = ShaderResource.parse("example:particle.vsh");
        ShaderResource fragment = ShaderResource.parse("example:particle.fsh");
        ShaderProgramDefinition program = new ShaderProgramDefinition(vertex, fragment);
        return new PreparedRenderPass(
                new RenderPassDefinition(
                        "particle",
                        RenderPassType.PARTICLE,
                        program,
                        BlendMode.ALPHA,
                        0
                ),
                new PreparedShaderProgram(
                        program,
                        new ShaderSource(vertex, ShaderStage.VERTEX, "void main() {}"),
                        new ShaderSource(fragment, ShaderStage.FRAGMENT, "void main() {}"),
                        new ShaderBindings(samplers, uniformBlocks)
                )
        );
    }
}
