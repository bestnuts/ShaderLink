package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.fabric.shader.MinecraftShaderEnvironments;
import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL31;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class OpenGlRuntimeProgram implements AutoCloseable {

    private static final Pattern VULKAN_INDEX = Pattern.compile("\\bgl_(?:VertexIndex|InstanceIndex)\\b");
    private static final Pattern VERSION = Pattern.compile("(?m)^[\\t ]*#[\\t ]*version[^\\r\\n]*");

    private final int id;
    private final List<String> samplers;
    private final List<String> uniformBlocks;
    private boolean closed;

    private OpenGlRuntimeProgram(
            int id,
            List<String> samplers,
            List<String> uniformBlocks
    ) {
        this.id = id;
        this.samplers = List.copyOf(samplers);
        this.uniformBlocks = List.copyOf(uniformBlocks);
    }

    static OpenGlRuntimeProgram compile(PreparedRenderPass pass) {
        PreparedRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        ShaderBindings bindings = MinecraftShaderEnvironments.openGlBindings(renderPass);
        return compile(
                openGlSource(renderPass.program().vertexSource().content()),
                openGlSource(renderPass.program().fragmentSource().content()),
                bindings.samplerNames(),
                bindings.uniformBlockNames(),
                renderPass.definition().name()
        );
    }

    /**
     * Pack shaders may follow the Vulkan spelling of the vertex and instance index built-ins that
     * Minecraft's own shaders use. OpenGL only knows the older names, so they are mapped back.
     */
    static String openGlSource(String source) {
        if (!VULKAN_INDEX.matcher(source).find()) {
            return source;
        }
        Matcher version = VERSION.matcher(source);
        if (!version.find()) {
            return source;
        }
        int line = source.substring(0, version.end()).split("\n", -1).length;
        return source.substring(0, version.end())
                + "\n#define gl_VertexIndex gl_VertexID\n#define gl_InstanceIndex gl_InstanceID\n#line " + (line + 1)
                + source.substring(version.end());
    }

    static OpenGlRuntimeProgram compile(
            String vertexSource,
            String fragmentSource,
            List<String> samplers,
            List<String> uniformBlocks,
            String label
    ) {
        int vertex = compileShader(
                GL20.GL_VERTEX_SHADER,
                vertexSource,
                label + " vertex"
        );
        int fragment = 0;
        int program = 0;

        try {
            fragment = compileShader(
                    GL20.GL_FRAGMENT_SHADER,
                    fragmentSource,
                    label + " fragment"
            );
            program = GL20.glCreateProgram();
            GL20.glAttachShader(program, vertex);
            GL20.glAttachShader(program, fragment);
            GL20.glLinkProgram(program);
            if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL20.GL_FALSE) {
                throw new IllegalStateException(
                        "OpenGL program link failed for " + label + ": "
                                + GL20.glGetProgramInfoLog(program)
                );
            }

            List<String> activeSamplers = activeSamplers(program, samplers);
            List<String> activeUniformBlocks = activeUniformBlocks(program, uniformBlocks);
            return new OpenGlRuntimeProgram(program, activeSamplers, activeUniformBlocks);
        } catch (RuntimeException exception) {
            if (program != 0) {
                GL20.glDeleteProgram(program);
            }
            throw exception;
        } finally {
            GL20.glDeleteShader(vertex);
            if (fragment != 0) {
                GL20.glDeleteShader(fragment);
            }
        }
    }

    int id() {
        requireOpen();
        return id;
    }

    List<String> samplers() {
        requireOpen();
        return samplers;
    }

    List<String> uniformBlocks() {
        requireOpen();
        return uniformBlocks;
    }

    private static int compileShader(int type, String source, String label) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, Objects.requireNonNull(source, "source"));
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL20.GL_FALSE) {
            String diagnostics = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("OpenGL shader compilation failed for " + label + ": " + diagnostics);
        }
        return shader;
    }

    private static List<String> activeSamplers(int program, List<String> samplerNames) {
        List<String> declared = List.copyOf(samplerNames);
        int previousProgram = GL20.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        try {
            GL20.glUseProgram(program);
            for (int unit = 0; unit < declared.size(); unit++) {
                String name = declared.get(unit);
                int location = GL20.glGetUniformLocation(program, name);
                if (location >= 0) {
                    GL20.glUniform1i(location, unit);
                }
            }
        } finally {
            GL20.glUseProgram(previousProgram);
        }
        return List.copyOf(declared);
    }

    private static List<String> activeUniformBlocks(int program, List<String> uniformBlockNames) {
        List<String> declared = List.copyOf(uniformBlockNames);
        for (int binding = 0; binding < declared.size(); binding++) {
            String name = declared.get(binding);
            int index = GL31.glGetUniformBlockIndex(program, name);
            if (index != GL31.GL_INVALID_INDEX) {
                GL31.glUniformBlockBinding(program, index, binding);
            }
        }
        return List.copyOf(declared);
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("OpenGL post-composite program is closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            GL20.glDeleteProgram(id);
        }
    }
}
