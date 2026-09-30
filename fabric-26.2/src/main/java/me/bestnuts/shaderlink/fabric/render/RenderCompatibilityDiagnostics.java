package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemDisplayContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;

public final class RenderCompatibilityDiagnostics {

    private static final Logger LOGGER = LoggerFactory.getLogger(RenderCompatibilityDiagnostics.class);
    private static final RenderCompatibilityDiagnostics INSTANCE = new RenderCompatibilityDiagnostics();

    private final EnumMap<RenderPassType, Integer> scheduledPasses = new EnumMap<>(RenderPassType.class);
    private final EnumSet<RenderPassType> observedExecutions = EnumSet.noneOf(RenderPassType.class);
    private final EnumSet<ItemDisplayContext> observedItemContexts = EnumSet.noneOf(ItemDisplayContext.class);
    private final EnumSet<ItemDisplayContext> skippedItemContexts = EnumSet.noneOf(ItemDisplayContext.class);
    private final EnumMap<RenderPassType, String> skippedPasses = new EnumMap<>(RenderPassType.class);
    private final EnumMap<RenderPassType, String> failedPasses = new EnumMap<>(RenderPassType.class);
    private boolean sodiumLoaded;
    private boolean irisLoaded;

    private RenderCompatibilityDiagnostics() {
    }

    public static RenderCompatibilityDiagnostics instance() {
        return INSTANCE;
    }

    public synchronized void refresh(Collection<? extends CompiledPipeline> pipelines) {
        scheduledPasses.clear();
        observedExecutions.clear();
        observedItemContexts.clear();
        skippedItemContexts.clear();
        skippedPasses.clear();
        failedPasses.clear();
        FabricLoader loader = FabricLoader.getInstance();
        sodiumLoaded = loader.isModLoaded("sodium");
        irisLoaded = loader.isModLoaded("iris");

        for (CompiledPipeline pipeline : Objects.requireNonNull(pipelines, "pipelines")) {
            pipeline.passes().forEach(pass -> scheduledPasses.merge(
                    pass.prepared().definition().type(),
                    1,
                    Integer::sum
            ));
        }

        LOGGER.info(
                "ShaderLink compatibility environment sodium={}, iris={}, scheduled={}",
                sodiumLoaded,
                irisLoaded,
                scheduledPasses
        );
    }

    public synchronized void executed(RenderPassType type) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        if (observedExecutions.add(passType)) {
            LOGGER.info("ShaderLink compatibility observed {} execution", passType);
        }
    }

    public synchronized void skipped(RenderPassType type, String reason) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        String skipReason = requireReason(reason);
        if (!skipReason.equals(skippedPasses.put(passType, skipReason))) {
            LOGGER.warn("ShaderLink compatibility skipped {}: {}", passType, skipReason);
        }
    }

    public synchronized void executedItem(ItemDisplayContext context) {
        ItemDisplayContext displayContext = Objects.requireNonNull(context, "context");
        executed(RenderPassType.ITEM);
        if (observedItemContexts.add(displayContext)) {
            LOGGER.info("ShaderLink compatibility observed ITEM context {}", displayContext);
        }
    }

    public synchronized void skippedItem(ItemDisplayContext context, String reason) {
        ItemDisplayContext displayContext = Objects.requireNonNull(context, "context");
        String skipReason = requireReason(reason);
        skipped(RenderPassType.ITEM, skipReason);
        if (skippedItemContexts.add(displayContext)) {
            LOGGER.warn("ShaderLink compatibility skipped ITEM context {}: {}", displayContext, skipReason);
        }
    }

    public synchronized void failed(RenderPassType type, RuntimeException failure) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        RuntimeException exception = Objects.requireNonNull(failure, "failure");
        String message = exception.getClass().getSimpleName() + ": " + exception.getMessage();
        failedPasses.put(passType, message);
        LOGGER.error("ShaderLink compatibility failed {}", passType, exception);
    }

    public synchronized CompatibilitySnapshot snapshot() {
        return new CompatibilitySnapshot(
                sodiumLoaded,
                irisLoaded,
                scheduledPasses,
                observedExecutions,
                observedItemContexts,
                skippedItemContexts,
                skippedPasses,
                failedPasses
        );
    }

    private String requireReason(String reason) {
        String value = Objects.requireNonNull(reason, "reason");
        if (value.isBlank()) {
            throw new IllegalArgumentException("reason must not be blank");
        }
        return value;
    }
}
