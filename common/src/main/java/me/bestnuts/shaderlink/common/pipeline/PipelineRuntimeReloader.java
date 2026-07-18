package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class PipelineRuntimeReloader {

    private final PipelineCompiler compiler;
    private final PipelineRegistryImpl definitionRegistry;
    private final PreparedPipelineRegistry preparedRegistry;
    private final CompiledPipelineRegistry compiledRegistry;

    public PipelineRuntimeReloader(
            PipelineCompiler compiler,
            PipelineRegistryImpl definitionRegistry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry
    ) {
        this.compiler = Objects.requireNonNull(compiler, "compiler");
        this.definitionRegistry = Objects.requireNonNull(definitionRegistry, "definitionRegistry");
        this.preparedRegistry = Objects.requireNonNull(preparedRegistry, "preparedRegistry");
        this.compiledRegistry = Objects.requireNonNull(compiledRegistry, "compiledRegistry");
    }

    public void reload(
            Collection<? extends ShaderPipeline> resourcePipelines,
            Collection<? extends PreparedPipeline> preparedPipelines
    ) {
        Collection<? extends ShaderPipeline> definitions = Objects.requireNonNull(
                resourcePipelines,
                "resourcePipelines"
        );
        Collection<? extends PreparedPipeline> prepared = Objects.requireNonNull(
                preparedPipelines,
                "preparedPipelines"
        );
        List<CompiledPipeline> compiled;

        try {
            compiled = compiler.compile(prepared);
        } catch (RuntimeException failure) {
            restorePrevious(failure);
            throw failure;
        }

        try {
            definitionRegistry.replaceResources(definitions);
            preparedRegistry.replace(prepared);
            List<CompiledPipeline> previous = compiledRegistry.replace(compiled);
            CompiledPipelineRegistry.closeAll(previous);
        } catch (RuntimeException failure) {
            CompiledPipelineRegistry.closeAll(compiled);
            restorePrevious(failure);
            throw failure;
        }
    }

    public PipelineReloadResult reloadIsolated(
            Collection<? extends ShaderPipeline> resourcePipelines,
            Collection<? extends PreparedPipeline> preparedPipelines,
            Collection<String> preservedPipelineIds
    ) {
        Map<String, ShaderPipeline> desiredResources = indexDefinitions(resourcePipelines);
        Map<String, PreparedPipeline> candidates = indexPrepared(preparedPipelines);
        Set<String> preservedIds = Set.copyOf(Objects.requireNonNull(
                preservedPipelineIds,
                "preservedPipelineIds"
        ));
        Map<String, ShaderPipeline> previousResources = indexDefinitions(definitionRegistry.resourcePipelines());
        Map<String, PreparedPipeline> previousPrepared = indexPrepared(preparedRegistry.pipelines());
        Map<String, CompiledPipeline> previousCompiled = indexCompiled(compiledRegistry.pipelines());
        Map<String, PreparedPipeline> committedPrepared = new HashMap<>();
        Map<String, CompiledPipeline> committedCompiled = new HashMap<>();
        Map<String, RuntimeException> failures = new HashMap<>();
        Set<CompiledPipeline> newlyCompiled = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

        for (PreparedPipeline candidate : candidates.values().stream()
                .sorted(Comparator.comparing(PreparedPipeline::id))
                .toList()) {
            String id = candidate.id();
            if (preservedIds.contains(id)) {
                retainPrevious(id, previousPrepared, previousCompiled, committedPrepared, committedCompiled);
                restorePreviousResource(id, desiredResources, previousResources);
                continue;
            }

            try {
                CompiledPipeline compiled = compiler.compile(List.of(candidate)).getFirst();
                committedPrepared.put(id, candidate);
                committedCompiled.put(id, compiled);
                newlyCompiled.add(compiled);
            } catch (RuntimeException failure) {
                failures.put(id, failure);
                retainPrevious(id, previousPrepared, previousCompiled, committedPrepared, committedCompiled);
                restorePreviousResource(id, desiredResources, previousResources);
            }
        }

        for (String preservedId : preservedIds) {
            if (!candidates.containsKey(preservedId)) {
                retainPrevious(
                        preservedId,
                        previousPrepared,
                        previousCompiled,
                        committedPrepared,
                        committedCompiled
                );
                restorePreviousResource(preservedId, desiredResources, previousResources);
            }
        }

        List<CompiledPipeline> stale;
        try {
            definitionRegistry.replaceResources(desiredResources.values());
            preparedRegistry.replace(committedPrepared.values());
            stale = compiledRegistry.replace(committedCompiled.values());
        } catch (RuntimeException failure) {
            CompiledPipelineRegistry.closeAll(newlyCompiled);
            throw failure;
        }
        Set<CompiledPipeline> retainedCompiled = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        retainedCompiled.addAll(committedCompiled.values());
        CompiledPipelineRegistry.closeAll(stale.stream()
                .filter(pipeline -> !retainedCompiled.contains(pipeline))
                .toList());

        return new PipelineReloadResult(failures);
    }

    private void restorePrevious(RuntimeException failure) {
        try {
            List<CompiledPipeline> restored = compiler.compile(preparedRegistry.pipelines());
            List<CompiledPipeline> stale = compiledRegistry.replace(restored);
            CompiledPipelineRegistry.closeAll(stale);
        } catch (RuntimeException recoveryFailure) {
            failure.addSuppressed(recoveryFailure);
        }
    }

    private void retainPrevious(
            String id,
            Map<String, PreparedPipeline> previousPrepared,
            Map<String, CompiledPipeline> previousCompiled,
            Map<String, PreparedPipeline> committedPrepared,
            Map<String, CompiledPipeline> committedCompiled
    ) {
        PreparedPipeline prepared = previousPrepared.get(id);
        CompiledPipeline compiled = previousCompiled.get(id);
        if (prepared != null && compiled != null) {
            committedPrepared.put(id, prepared);
            committedCompiled.put(id, compiled);
        }
    }

    private void restorePreviousResource(
            String id,
            Map<String, ShaderPipeline> desiredResources,
            Map<String, ShaderPipeline> previousResources
    ) {
        ShaderPipeline previous = previousResources.get(id);
        if (previous == null) {
            desiredResources.remove(id);
        } else {
            desiredResources.put(id, previous);
        }
    }

    private Map<String, ShaderPipeline> indexDefinitions(
            Collection<? extends ShaderPipeline> pipelines
    ) {
        Map<String, ShaderPipeline> indexed = new HashMap<>();
        for (ShaderPipeline pipeline : Objects.requireNonNull(pipelines, "resourcePipelines")) {
            ShaderPipeline definition = Objects.requireNonNull(pipeline, "pipeline");
            if (indexed.putIfAbsent(definition.id(), definition) != null) {
                throw new IllegalArgumentException("Duplicate resource pipeline: " + definition.id());
            }
        }
        return indexed;
    }

    private Map<String, PreparedPipeline> indexPrepared(
            Collection<? extends PreparedPipeline> pipelines
    ) {
        Map<String, PreparedPipeline> indexed = new HashMap<>();
        for (PreparedPipeline pipeline : Objects.requireNonNull(pipelines, "preparedPipelines")) {
            PreparedPipeline prepared = Objects.requireNonNull(pipeline, "pipeline");
            if (indexed.putIfAbsent(prepared.id(), prepared) != null) {
                throw new IllegalArgumentException("Duplicate prepared pipeline: " + prepared.id());
            }
        }
        return indexed;
    }

    private Map<String, CompiledPipeline> indexCompiled(
            Collection<? extends CompiledPipeline> pipelines
    ) {
        Map<String, CompiledPipeline> indexed = new HashMap<>();
        for (CompiledPipeline pipeline : Objects.requireNonNull(pipelines, "compiledPipelines")) {
            CompiledPipeline compiled = Objects.requireNonNull(pipeline, "pipeline");
            if (indexed.putIfAbsent(compiled.id(), compiled) != null) {
                throw new IllegalArgumentException("Duplicate compiled pipeline: " + compiled.id());
            }
        }
        return indexed;
    }
}
