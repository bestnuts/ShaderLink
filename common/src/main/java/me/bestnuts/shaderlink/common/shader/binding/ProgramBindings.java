package me.bestnuts.shaderlink.common.shader.binding;

import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.preprocess.GlslPreprocessorEvaluator;
import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bindings of one vertex and fragment shader pair.
 *
 * <p>{@link #allBranches()} lists every declaration regardless of conditional compilation; it is computed
 * when the program is prepared, so a malformed declaration in any branch still fails preparation.
 * {@link #active(PreprocessorEnvironment)} lists only the declarations a compiler sees with the given
 * macros, and is computed on first use for each environment.
 */
public final class ProgramBindings {

    private static final GlslPreprocessorEvaluator EVALUATOR = new GlslPreprocessorEvaluator();

    private final @Nullable ShaderSource vertex;
    private final @Nullable ShaderSource fragment;
    private final GlslBindingAnalyzer analyzer;
    private final ShaderBindings allBranches;
    private final Map<PreprocessorEnvironment, ShaderBindings> active = new ConcurrentHashMap<>();

    private ProgramBindings(
            @Nullable ShaderSource vertex,
            @Nullable ShaderSource fragment,
            GlslBindingAnalyzer analyzer,
            ShaderBindings allBranches
    ) {
        this.vertex = vertex;
        this.fragment = fragment;
        this.analyzer = analyzer;
        this.allBranches = allBranches;
    }

    public static ProgramBindings analyze(GlslBindingAnalyzer analyzer, ShaderSource vertex, ShaderSource fragment) {
        GlslBindingAnalyzer bindingAnalyzer = Objects.requireNonNull(analyzer, "analyzer");
        ShaderSource vertexSource = Objects.requireNonNull(vertex, "vertex");
        ShaderSource fragmentSource = Objects.requireNonNull(fragment, "fragment");
        return new ProgramBindings(
                vertexSource,
                fragmentSource,
                bindingAnalyzer,
                bindingAnalyzer.analyze(vertexSource).merge(bindingAnalyzer.analyze(fragmentSource))
        );
    }

    /**
     * Bindings that do not depend on any macro, for programs built without shader sources to analyze.
     */
    public static ProgramBindings fixed(ShaderBindings bindings) {
        return new ProgramBindings(null, null, new GlslBindingAnalyzer(), Objects.requireNonNull(bindings, "bindings"));
    }

    public ShaderBindings allBranches() {
        return allBranches;
    }

    public ShaderBindings active(PreprocessorEnvironment environment) {
        PreprocessorEnvironment macros = Objects.requireNonNull(environment, "environment");
        if (vertex == null || fragment == null) {
            return allBranches;
        }
        return active.computeIfAbsent(macros, this::analyzeActive);
    }

    private ShaderBindings analyzeActive(PreprocessorEnvironment environment) {
        ShaderSource vertexSource = Objects.requireNonNull(vertex);
        ShaderSource fragmentSource = Objects.requireNonNull(fragment);
        return analyzer.analyze(activeSource(vertexSource, environment))
                .merge(analyzer.analyze(activeSource(fragmentSource, environment)));
    }

    private static ShaderSource activeSource(ShaderSource source, PreprocessorEnvironment environment) {
        return new ShaderSource(
                source.resource(),
                source.stage(),
                EVALUATOR.activeSource(source.content(), environment)
        );
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ProgramBindings bindings && allBranches.equals(bindings.allBranches);
    }

    @Override
    public int hashCode() {
        return allBranches.hashCode();
    }

    @Override
    public String toString() {
        return allBranches.toString();
    }
}
