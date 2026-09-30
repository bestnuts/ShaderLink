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

class LineShaderBindingPolicyTest {

    private final LineShaderBindingPolicy policy = new LineShaderBindingPolicy(name -> name.startsWith("ShaderLink"));

    @Test
    void acceptsLineUniformsAndRejectsSamplers() {
        assertDoesNotThrow(() -> policy.validate(pass(
                List.of(),
                List.of(
                        new ShaderUniformBlockBinding("DynamicTransforms", "dynamic"),
                        new ShaderUniformBlockBinding("Projection", "projection"),
                        new ShaderUniformBlockBinding("Fog", "fog"),
                        new ShaderUniformBlockBinding("Globals", "globals"),
                        new ShaderUniformBlockBinding("ShaderLinkWorld", "world")
                )
        )));
        assertThrows(IllegalArgumentException.class, () -> policy.validate(pass(
                List.of(new ShaderSamplerBinding("Sampler0", "sampler2D")),
                List.of()
        )));
    }

    private PreparedRenderPass pass(
            List<ShaderSamplerBinding> samplers,
            List<ShaderUniformBlockBinding> uniformBlocks
    ) {
        ShaderResource vertex = ShaderResource.parse("example:line.vsh");
        ShaderResource fragment = ShaderResource.parse("example:line.fsh");
        ShaderProgramDefinition program = new ShaderProgramDefinition(vertex, fragment);
        return new PreparedRenderPass(
                new RenderPassDefinition("line", RenderPassType.LINE, program, BlendMode.ALPHA, 0),
                new PreparedShaderProgram(
                        program,
                        new ShaderSource(vertex, ShaderStage.VERTEX, "void main() {}"),
                        new ShaderSource(fragment, ShaderStage.FRAGMENT, "void main() {}"),
                        new ShaderBindings(samplers, uniformBlocks)
                )
        );
    }
}
