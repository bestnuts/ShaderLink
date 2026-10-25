package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPass;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.common.shader.MojangShaderImportReader;
import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PipelinePreparerTest {

    @Test
    void exposesBindingsForAMacroEnvironment() {
        PipelinePreparer preparer = new PipelinePreparer(new ShaderSourceLoader(resource -> resource.path().endsWith(".fsh")
                ? "#ifdef GLINT\nuniform sampler2D GlintSampler;\n#endif\nuniform sampler2D Sampler0;\nvoid main() {}\n"
                : "void main() {}\n"));

        PreparedShaderProgram program = preparer.prepare(List.of(new ShaderPipelineDefinition(
                "example:main",
                List.of(pass("main", "shaders/core/main.vsh", "shaders/core/main.fsh"))
        ))).getFirst().passes().getFirst().program();

        assertEquals(List.of("GlintSampler", "Sampler0"), program.bindings().samplerNames());
        assertEquals(List.of("Sampler0"), program.bindings(PreprocessorEnvironment.EMPTY).samplerNames());
        assertEquals(
                List.of("GlintSampler", "Sampler0"),
                program.bindings(PreprocessorEnvironment.builder().define("GLINT").build()).samplerNames()
        );
    }

    @Test
    void preparesSourcesAndCachesSharedPrograms() {
        AtomicInteger reads = new AtomicInteger();
        PipelinePreparer preparer = new PipelinePreparer(new ShaderSourceLoader(resource -> {
            reads.incrementAndGet();
            return "void main() {}";
        }));
        RenderPass first = pass("first", "shaders/core/shared.vsh", "shaders/core/shared.fsh");
        RenderPass second = pass("second", "shaders/core/shared.vsh", "shaders/core/shared.fsh");
        ShaderPipeline pipeline = new ShaderPipelineDefinition("example:main", List.of(first, second));

        PreparedPipeline prepared = preparer.prepare(List.of(pipeline)).getFirst();

        assertEquals(2, reads.get());
        assertSame(
                prepared.passes().get(0).program().vertexSource(),
                prepared.passes().get(1).program().vertexSource()
        );
        assertEquals("void main() {}", prepared.passes().getFirst().program().fragmentSource().content());
    }

    @Test
    void reportsPipelineAndPassWhenSourceLoadingFails() {
        PipelinePreparer preparer = new PipelinePreparer(new ShaderSourceLoader(resource -> {
            throw new FileNotFoundException(resource.toString());
        }));
        ShaderPipeline pipeline = new ShaderPipelineDefinition(
                "example:broken",
                List.of(pass("main", "shaders/core/main.vsh", "shaders/core/main.fsh"))
        );

        PipelinePreparationException exception = assertThrows(
                PipelinePreparationException.class,
                () -> preparer.prepare(List.of(pipeline))
        );

        assertEquals("Failed to prepare pipeline example:broken pass main", exception.getMessage());
        assertInstanceOf(RuntimeException.class, exception.getCause());
    }

    @Test
    void discoversBindingsFromImportedAndStageSources() {
        Map<ShaderResource, String> sources = Map.of(
                ShaderResource.parse("example:shaders/core/main.vsh"), """
                        #version 150
                        #moj_import <example:globals.glsl>
                        uniform sampler2D Sampler2;
                        void main() {}
                        """,
                ShaderResource.parse("example:shaders/core/main.fsh"), """
                        #version 150
                        #moj_import <example:globals.glsl>
                        uniform sampler2D Sampler0;
                        void main() {}
                        """,
                ShaderResource.parse("example:shaders/include/globals.glsl"), """
                        layout(std140) uniform Globals {
                            vec2 ScreenSize;
                        };
                        """
        );
        PipelinePreparer preparer = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(resource -> sources.get(resource))
        ));

        PreparedPipeline prepared = preparer.prepare(List.of(new ShaderPipelineDefinition(
                "example:main",
                List.of(pass("main", "shaders/core/main.vsh", "shaders/core/main.fsh"))
        ))).getFirst();

        assertEquals(
                List.of("Sampler2", "Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of("Globals"),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void rejectsWrongStageExtensionAndResourceRoot() {
        PipelinePreparer preparer = new PipelinePreparer(new ShaderSourceLoader(resource -> "void main() {}"));

        assertThrows(
                PipelinePreparationException.class,
                () -> preparer.prepare(List.of(new ShaderPipelineDefinition(
                        "example:wrong_extension",
                        List.of(pass("main", "shaders/core/main.fsh", "shaders/core/main.fsh"))
                )))
        );
        assertThrows(
                PipelinePreparationException.class,
                () -> preparer.prepare(List.of(new ShaderPipelineDefinition(
                        "example:wrong_root",
                        List.of(pass("main", "main.vsh", "shaders/core/main.fsh"))
                )))
        );
    }

    @Test
    void acceptsShaderLinkIsolatedResourceRoot() {
        PipelinePreparer preparer = new PipelinePreparer(new ShaderSourceLoader(resource -> "void main() {}"));
        ShaderPipeline pipeline = new ShaderPipelineDefinition(
                "example:isolated",
                List.of(pass(
                        "main",
                        "shaderlink/shaders/core/main.vsh",
                        "shaderlink/shaders/core/main.fsh"
                ))
        );

        PreparedPipeline prepared = preparer.prepare(List.of(pipeline)).getFirst();

        assertEquals(
                "example:shaderlink/shaders/core/main.vsh",
                prepared.passes().getFirst().program().vertexSource().resource().toString()
        );
    }

    private RenderPass pass(String name, String vertex, String fragment) {
        return new RenderPassDefinition(
                name,
                RenderPassType.FULLSCREEN,
                new ShaderProgramDefinition(
                        ShaderResource.parse("example:" + vertex),
                        ShaderResource.parse("example:" + fragment)
                ),
                BlendMode.OPAQUE,
                0
        );
    }
}
