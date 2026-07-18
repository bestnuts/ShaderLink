package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.common.pipeline.PipelineLoader;
import me.bestnuts.shaderlink.common.pipeline.PipelineLoadingException;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

final class PipelineResourceLoader {

    private final PipelineLoader pipelineLoader;

    PipelineResourceLoader(PipelineLoader pipelineLoader) {
        this.pipelineLoader = Objects.requireNonNull(pipelineLoader, "pipelineLoader");
    }

    List<ShaderPipeline> load(ResourceManager resourceManager) {
        PipelineResourceLoadResult result = loadIsolated(resourceManager);
        if (!result.failures().isEmpty()) {
            throw result.failures().values().iterator().next();
        }
        return result.pipelines();
    }

    PipelineResourceLoadResult loadIsolated(ResourceManager resourceManager) {
        Map<Identifier, Resource> resources = Objects.requireNonNull(resourceManager, "resourceManager")
                .listResources(PipelineResourcePath.DIRECTORY, PipelineResourcePath::matches);
        List<Map.Entry<Identifier, Resource>> orderedResources = resources.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
                .toList();
        List<ShaderPipeline> pipelines = new ArrayList<>(orderedResources.size());
        Map<String, RuntimeException> failures = new HashMap<>();

        for (Map.Entry<Identifier, Resource> entry : orderedResources) {
            Identifier resourceId = entry.getKey();
            String pipelineId = PipelineResourcePath.pipelineId(resourceId);

            try (Reader reader = entry.getValue().openAsReader()) {
                pipelines.add(pipelineLoader.load(pipelineId, reader));
            } catch (IOException exception) {
                failures.put(
                        pipelineId,
                        new PipelineLoadingException("Failed to read pipeline resource " + resourceId, exception)
                );
            } catch (RuntimeException exception) {
                failures.put(
                        pipelineId,
                        new PipelineLoadingException("Failed to load pipeline resource " + resourceId, exception)
                );
            }
        }

        return new PipelineResourceLoadResult(pipelines, failures);
    }
}
