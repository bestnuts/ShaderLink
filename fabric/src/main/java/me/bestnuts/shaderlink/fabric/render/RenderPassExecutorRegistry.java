package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.RenderExecutionKind;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.EnumSet;
import java.util.List;

import org.jspecify.annotations.Nullable;

public final class RenderPassExecutorRegistry {

    private final Map<RenderPassType, RenderPassExecutor> executors = new EnumMap<>(RenderPassType.class);
    private final Set<RenderPassType> geometryTypes = EnumSet.noneOf(RenderPassType.class);
    private final Set<RenderPassType> uiTypes = EnumSet.noneOf(RenderPassType.class);
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final RenderPassExecutionPolicy executionPolicy;
    private @Nullable RenderPassExecutor worldStageExecutor;

    public RenderPassExecutorRegistry() {
        this(RenderPassExecutionPolicy.allowAll());
    }

    public RenderPassExecutorRegistry(RenderPassExecutionPolicy executionPolicy) {
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
    }

    public static RenderPassExecutorRegistry withScreenSpacePasses(FullscreenPipelineExecutor executor) {
        return withScreenSpacePasses(executor, RenderPassExecutionPolicy.allowAll());
    }

    public static RenderPassExecutorRegistry withScreenSpacePasses(
            FullscreenPipelineExecutor executor,
            RenderPassExecutionPolicy executionPolicy
    ) {
        FullscreenPipelineExecutor fullscreenExecutor = Objects.requireNonNull(executor, "executor");
        RenderPassExecutor screenSpaceExecutor = fullscreenExecutor::executeScheduled;
        return new RenderPassExecutorRegistry(executionPolicy)
                .registerExecutor(RenderPassType.FULLSCREEN, screenSpaceExecutor)
                .registerExecutor(RenderPassType.TERRAIN, screenSpaceExecutor)
                .registerExecutor(RenderPassType.SKY, screenSpaceExecutor)
                .registerExecutor(RenderPassType.STARS, screenSpaceExecutor)
                .registerExecutor(RenderPassType.CLOUDS, screenSpaceExecutor)
                .registerGeometryType(RenderPassType.ENTITY)
                .registerGeometryType(RenderPassType.BLOCK)
                .registerGeometryType(RenderPassType.ITEM)
                .registerGeometryType(RenderPassType.PARTICLE)
                .registerGeometryType(RenderPassType.LINE)
                .registerGeometryType(RenderPassType.MAP)
                .registerUiType(RenderPassType.GUI)
                .registerUiType(RenderPassType.GUI_TEXTURED)
                .registerUiType(RenderPassType.TEXT)
                .registerWorldStageExecutor(screenSpaceExecutor);
    }

    public void execute(
            RenderPassType type,
            Collection<? extends CompiledPipeline> pipelines,
            RenderTarget target
    ) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        RenderPassExecutor executor = executors.get(passType);
        if (executor == null) {
            throw new UnsupportedOperationException("No executor registered for render type " + passType);
        }
        executor.execute(
                allowed(scheduler.schedule(pipelines, passType)),
                Objects.requireNonNull(target, "target")
        );
    }

    public void execute(
            WorldRenderStage worldStage,
            Collection<? extends CompiledPipeline> pipelines,
            RenderTarget target
    ) {
        RenderPassExecutor executor = worldStageExecutor;
        if (executor == null) {
            throw new UnsupportedOperationException("No executor registered for world render stages");
        }
        executor.execute(
                allowed(scheduler.schedule(pipelines, Objects.requireNonNull(worldStage, "worldStage"))),
                Objects.requireNonNull(target, "target")
        );
    }

    public void execute(
            RenderPassType type,
            WorldRenderStage worldStage,
            Collection<? extends CompiledPipeline> pipelines,
            RenderTarget target
    ) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        WorldRenderStage stage = Objects.requireNonNull(worldStage, "worldStage");
        if (!passType.supports(stage)) {
            throw new IllegalArgumentException(passType + " does not support world stage " + stage);
        }
        RenderPassExecutor executor = executors.get(passType);
        if (executor == null) {
            throw new UnsupportedOperationException("No executor registered for render type " + passType);
        }
        executor.execute(
                allowed(scheduler.schedule(pipelines, passType, stage)),
                Objects.requireNonNull(target, "target")
        );
    }

    public Set<RenderPassType> supportedTypes() {
        Set<RenderPassType> supported = EnumSet.noneOf(RenderPassType.class);
        supported.addAll(executors.keySet());
        supported.addAll(geometryTypes);
        supported.addAll(uiTypes);
        return Set.copyOf(supported);
    }

    private List<ScheduledRenderPass> allowed(List<ScheduledRenderPass> passes) {
        return passes.stream()
                .filter(pass -> {
                    RenderPassType type = pass.pass().prepared().definition().type();
                    if (executionPolicy.allows(type)) {
                        return true;
                    }
                    RenderCompatibilityDiagnostics.instance().skipped(
                            type,
                            RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON
                    );
                    return false;
                })
                .toList();
    }

    RenderPassExecutorRegistry registerExecutor(RenderPassType type, RenderPassExecutor executor) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        RenderPassExecutor passExecutor = Objects.requireNonNull(executor, "executor");
        if (executors.putIfAbsent(passType, passExecutor) != null) {
            throw new IllegalStateException("Executor already registered for render type " + passType);
        }
        return this;
    }

    RenderPassExecutorRegistry registerWorldStageExecutor(RenderPassExecutor executor) {
        if (worldStageExecutor != null) {
            throw new IllegalStateException("World stage executor is already registered");
        }
        worldStageExecutor = Objects.requireNonNull(executor, "executor");
        return this;
    }

    RenderPassExecutorRegistry registerGeometryType(RenderPassType type) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        if (passType.executionKind() != RenderExecutionKind.GEOMETRY) {
            throw new IllegalArgumentException(passType + " is not a geometry render type");
        }
        if (!geometryTypes.add(passType)) {
            throw new IllegalStateException("Geometry type already registered: " + passType);
        }
        return this;
    }

    RenderPassExecutorRegistry registerUiType(RenderPassType type) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        if (passType.executionKind() != RenderExecutionKind.UI) {
            throw new IllegalArgumentException(passType + " is not a UI render type");
        }
        if (!uiTypes.add(passType)) {
            throw new IllegalStateException("UI type already registered: " + passType);
        }
        return this;
    }
}
