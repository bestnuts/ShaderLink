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

class UiShaderBindingPolicyTest {

    private final GuiShaderBindingPolicy gui = new GuiShaderBindingPolicy(
            name -> name.startsWith("ShaderLink")
    );
    private final GuiTexturedShaderBindingPolicy guiTextured = new GuiTexturedShaderBindingPolicy(
            name -> name.startsWith("ShaderLink")
    );
    private final TextShaderBindingPolicy text = new TextShaderBindingPolicy(
            name -> name.startsWith("ShaderLink")
    );

    @Test
    void acceptsCoreGuiAndCustomUniformsWithoutSamplers() {
        assertDoesNotThrow(() -> gui.validate(pass(
                RenderPassType.GUI,
                List.of(),
                List.of(
                        new ShaderUniformBlockBinding("DynamicTransforms", "dynamic"),
                        new ShaderUniformBlockBinding("Projection", "projection"),
                        new ShaderUniformBlockBinding("ShaderLinkPlayer", "player")
                )
        )));
    }

    @Test
    void rejectsTexturesInCoreGuiPass() {
        assertThrows(IllegalArgumentException.class, () -> gui.validate(pass(
                RenderPassType.GUI,
                List.of(new ShaderSamplerBinding("Sampler0", "sampler2D")),
                List.of()
        )));
    }

    @Test
    void acceptsOnlyTheCoreTextureInTexturedGuiPass() {
        assertDoesNotThrow(() -> guiTextured.validate(pass(
                RenderPassType.GUI_TEXTURED,
                List.of(new ShaderSamplerBinding("Sampler0", "sampler2D")),
                List.of(
                        new ShaderUniformBlockBinding("DynamicTransforms", "dynamic"),
                        new ShaderUniformBlockBinding("Projection", "projection")
                )
        )));
        assertThrows(IllegalArgumentException.class, () -> guiTextured.validate(pass(
                RenderPassType.GUI_TEXTURED,
                List.of(new ShaderSamplerBinding("Sampler1", "sampler2D")),
                List.of()
        )));
    }

    @Test
    void acceptsGuiAndWorldTextBindings() {
        assertDoesNotThrow(() -> text.validate(pass(
                RenderPassType.TEXT,
                List.of(
                        new ShaderSamplerBinding("Sampler0", "sampler2D"),
                        new ShaderSamplerBinding("Sampler2", "sampler2D")
                ),
                List.of(
                        new ShaderUniformBlockBinding("DynamicTransforms", "dynamic"),
                        new ShaderUniformBlockBinding("Projection", "projection"),
                        new ShaderUniformBlockBinding("Fog", "fog")
                )
        )));
    }

    @Test
    void requiresGlyphAtlasAndRejectsFramebufferBindings() {
        assertThrows(IllegalArgumentException.class, () -> text.validate(pass(
                RenderPassType.TEXT,
                List.of(),
                List.of()
        )));
        assertThrows(IllegalArgumentException.class, () -> text.validate(pass(
                RenderPassType.TEXT,
                List.of(new ShaderSamplerBinding("DepthSampler", "sampler2D")),
                List.of()
        )));
    }

    private PreparedRenderPass pass(
            RenderPassType type,
            List<ShaderSamplerBinding> samplers,
            List<ShaderUniformBlockBinding> uniformBlocks
    ) {
        ShaderResource vertex = ShaderResource.parse("example:ui.vsh");
        ShaderResource fragment = ShaderResource.parse("example:ui.fsh");
        ShaderProgramDefinition program = new ShaderProgramDefinition(vertex, fragment);
        return new PreparedRenderPass(
                new RenderPassDefinition("ui", type, program, BlendMode.ALPHA, 0),
                new PreparedShaderProgram(
                        program,
                        new ShaderSource(vertex, ShaderStage.VERTEX, "void main() {}"),
                        new ShaderSource(fragment, ShaderStage.FRAGMENT, "void main() {}"),
                        new ShaderBindings(samplers, uniformBlocks)
                )
        );
    }
}
