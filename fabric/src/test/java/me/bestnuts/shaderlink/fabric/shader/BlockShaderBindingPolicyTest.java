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

class BlockShaderBindingPolicyTest {

    private final BlockShaderBindingPolicy policy = new BlockShaderBindingPolicy();

    @Test
    void acceptsBlockAtlasLightmapAndChunkBindings() {
        assertDoesNotThrow(() -> policy.validate(pass(
                List.of(
                        new ShaderSamplerBinding("Sampler0", "sampler2D"),
                        new ShaderSamplerBinding("Sampler2", "sampler2D")
                ),
                List.of(
                        new ShaderUniformBlockBinding("Globals", "globals"),
                        new ShaderUniformBlockBinding("ChunkSection", "chunk"),
                        new ShaderUniformBlockBinding("TerrainUniform", "terrain"),
                        new ShaderUniformBlockBinding("Projection", "projection")
                )
        )));
    }

    @Test
    void requiresAtlasAndChunkSectionBindings() {
        assertThrows(
                IllegalArgumentException.class,
                () -> policy.validate(pass(
                        List.of(new ShaderSamplerBinding("Sampler0", "sampler2D")),
                        List.of()
                ))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> policy.validate(pass(
                        List.of(),
                        List.of(new ShaderUniformBlockBinding("ChunkSection", "chunk"))
                ))
        );
    }

    @Test
    void rejectsFramebufferAndUnknownUniformBindings() {
        assertThrows(
                IllegalArgumentException.class,
                () -> policy.validate(pass(
                        List.of(new ShaderSamplerBinding("DepthSampler", "sampler2D")),
                        List.of(new ShaderUniformBlockBinding("ChunkSection", "chunk"))
                ))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> policy.validate(pass(
                        List.of(new ShaderSamplerBinding("Sampler0", "sampler2D")),
                        List.of(
                                new ShaderUniformBlockBinding("ChunkSection", "chunk"),
                                new ShaderUniformBlockBinding("ShaderLinkPlayer", "player")
                        )
                ))
        );
    }

    @Test
    void acceptsMultiDrawBindingsWithoutChunkSection() {
        ShaderBindings bindings = new ShaderBindings(
                List.of(new ShaderSamplerBinding("Sampler0", "sampler2D")),
                List.of(new ShaderUniformBlockBinding("TerrainUniform", "terrain"))
        );

        assertDoesNotThrow(() -> policy.validate(bindings, false));
        assertThrows(IllegalArgumentException.class, () -> policy.validate(bindings, true));
    }

    @Test
    void acceptsRegisteredCustomUniformBlocks() {
        BlockShaderBindingPolicy customPolicy = new BlockShaderBindingPolicy(
                name -> name.equals("ShaderLinkWorld")
        );

        assertDoesNotThrow(() -> customPolicy.validate(pass(
                List.of(new ShaderSamplerBinding("Sampler0", "sampler2D")),
                List.of(
                        new ShaderUniformBlockBinding("ChunkSection", "chunk"),
                        new ShaderUniformBlockBinding("ShaderLinkWorld", "world")
                )
        )));
    }

    private PreparedRenderPass pass(
            List<ShaderSamplerBinding> samplers,
            List<ShaderUniformBlockBinding> uniformBlocks
    ) {
        ShaderResource vertex = ShaderResource.parse("example:block.vsh");
        ShaderResource fragment = ShaderResource.parse("example:block.fsh");
        ShaderProgramDefinition program = new ShaderProgramDefinition(vertex, fragment);
        return new PreparedRenderPass(
                new RenderPassDefinition(
                        "block",
                        RenderPassType.BLOCK,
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
