package me.bestnuts.shaderlink.fabric.resource;

import com.mojang.logging.LogUtils;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PipelineReloadResult;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipeline;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PipelineRuntimeReloader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.util.Collection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;

final class PipelineResourceReloadListener extends SimpleReloadListener<PipelineReloadSnapshot> {

    private static final Logger LOGGER = LogUtils.getLogger();
    private final PipelineResourceLoader resourceLoader;
    private final PipelineResourcePreparer resourcePreparer;
    private final PipelineRegistryImpl registry;
    private final PreparedPipelineRegistry preparedRegistry;
    private final PipelineRuntimeReloader runtimeReloader;
    private final Runnable reloadSuccess;

    PipelineResourceReloadListener(
            PipelineResourceLoader resourceLoader,
            PipelineResourcePreparer resourcePreparer,
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            PipelineRuntimeReloader runtimeReloader,
            Runnable reloadSuccess
    ) {
        this.resourceLoader = Objects.requireNonNull(resourceLoader, "resourceLoader");
        this.resourcePreparer = Objects.requireNonNull(resourcePreparer, "resourcePreparer");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.preparedRegistry = Objects.requireNonNull(preparedRegistry, "preparedRegistry");
        this.runtimeReloader = Objects.requireNonNull(runtimeReloader, "runtimeReloader");
        this.reloadSuccess = Objects.requireNonNull(reloadSuccess, "reloadSuccess");
    }

    @Override
    protected PipelineReloadSnapshot prepare(PreparableReloadListener.SharedState state) {
        PipelineResourceLoadResult loaded = resourceLoader.loadIsolated(state.resourceManager());
        Map<String, ShaderPipeline> resourcePipelines = loaded.pipelines().stream().collect(Collectors.toMap(
                ShaderPipeline::id,
                Function.identity()
        ));
        Map<String, ShaderPipeline> previousResources = registry.resourcePipelines().stream().collect(Collectors.toMap(
                ShaderPipeline::id,
                Function.identity()
        ));
        loaded.failures().keySet().forEach(id -> {
            ShaderPipeline previous = previousResources.get(id);
            if (previous != null) {
                resourcePipelines.put(id, previous);
            }
        });

        Collection<ShaderPipeline> activePipelines = registry.previewResources(resourcePipelines.values());
        List<PreparedPipeline> preparedPipelines = new ArrayList<>();
        Set<String> preservedIds = new HashSet<>();
        Map<String, RuntimeException> failures = new HashMap<>(loaded.failures());

        for (ShaderPipeline pipeline : activePipelines) {
            String id = pipeline.id();
            if (loaded.failures().containsKey(id)) {
                preserve(id, preparedPipelines, preservedIds);
                continue;
            }
            try {
                preparedPipelines.add(resourcePreparer.prepare(
                        state.resourceManager(),
                        List.of(pipeline)
                ).getFirst());
            } catch (RuntimeException failure) {
                failures.put(id, failure);
                preserve(id, preparedPipelines, preservedIds);
            }
        }

        return new PipelineReloadSnapshot(
                List.copyOf(resourcePipelines.values()),
                preparedPipelines,
                preservedIds,
                failures
        );
    }

    @Override
    protected void apply(PipelineReloadSnapshot snapshot, PreparableReloadListener.SharedState state) {
        PipelineReloadResult result = runtimeReloader.reloadIsolated(
                snapshot.resourcePipelines(),
                snapshot.preparedPipelines(),
                snapshot.preservedPipelineIds()
        );
        Map<String, RuntimeException> failures = new HashMap<>(snapshot.failures());
        failures.putAll(result.failures());
        failures.forEach((id, failure) -> LOGGER.warn(
                "ShaderLink pipeline {} reload failed; the previous version was retained when available",
                id,
                failure
        ));
        reloadSuccess.run();
    }

    private void preserve(
            String id,
            List<PreparedPipeline> preparedPipelines,
            Set<String> preservedIds
    ) {
        preservedIds.add(id);
        PreparedPipeline previous = preparedRegistry.get(id);
        if (previous != null) {
            preparedPipelines.add(previous);
        }
    }
}
