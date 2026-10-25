package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

public final class RenderPassExecutionPolicy {

    public static final String ACTIVE_SHADER_PACK_REASON = "active shader pack blocks world custom passes";
    public static final String SHADOW_PASS_REASON = "shader pack shadow pass does not replay custom geometry";

    private static final Set<RenderPassType> ACTIVE_SHADER_PACK_TYPES = EnumSet.of(
            RenderPassType.FULLSCREEN,
            RenderPassType.GUI,
            RenderPassType.GUI_TEXTURED,
            RenderPassType.TEXT
    );
    private static final RenderPassExecutionPolicy ALLOW_ALL = new RenderPassExecutionPolicy(() -> false, false);

    private final ShaderPackState shaderPackState;
    private final boolean batchWorldItems;
    private final BooleanSupplier openGlBackend;

    public RenderPassExecutionPolicy(ShaderPackState shaderPackState) {
        this(shaderPackState, false);
    }

    public RenderPassExecutionPolicy(ShaderPackState shaderPackState, boolean batchWorldItems) {
        this(shaderPackState, batchWorldItems, () -> true);
    }

    /**
     * @param openGlBackend whether the graphics backend is OpenGL; the post-composite replay draws with
     *        OpenGL directly, so world items are submitted directly and nothing is replayed otherwise
     */
    public RenderPassExecutionPolicy(
            ShaderPackState shaderPackState,
            boolean batchWorldItems,
            BooleanSupplier openGlBackend
    ) {
        this.shaderPackState = Objects.requireNonNull(shaderPackState, "shaderPackState");
        this.batchWorldItems = batchWorldItems;
        this.openGlBackend = Objects.requireNonNull(openGlBackend, "openGlBackend");
    }

    public static RenderPassExecutionPolicy allowAll() {
        return ALLOW_ALL;
    }

    public boolean allows(RenderPassType type) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        return !shaderPackState.active() || ACTIVE_SHADER_PACK_TYPES.contains(passType);
    }

    public boolean replaysAfterComposite(RenderPassType type) {
        RenderPassType passType = Objects.requireNonNull(type, "type");
        return shaderPackState.active()
                && !shaderPackState.renderingShadowPass()
                && openGlBackend.getAsBoolean()
                && (passType == RenderPassType.ENTITY
                || passType == RenderPassType.LINE
                || passType == RenderPassType.PARTICLE);
    }

    public boolean renderingShadowPass() {
        return shaderPackState.renderingShadowPass();
    }

    /** Why a world pass was not executed, so a shadow pass is not reported as a shader pack block. */
    public String skipReason() {
        return renderingShadowPass() ? SHADOW_PASS_REASON : ACTIVE_SHADER_PACK_REASON;
    }

    public boolean allowsItem(ItemDisplayContext context) {
        ItemDisplayContext displayContext = Objects.requireNonNull(context, "context");
        return !shaderPackState.active() || displayContext == ItemDisplayContext.GUI;
    }

    public boolean replaysItemAfterComposite(ItemDisplayContext context) {
        ItemDisplayContext displayContext = Objects.requireNonNull(context, "context");
        return !shaderPackState.renderingShadowPass()
                && (shaderPackState.active() || batchWorldItems)
                && displayContext != ItemDisplayContext.GUI
                && openGlBackend.getAsBoolean();
    }

    public boolean capturesAvatarDepth() {
        return replaysItemAfterComposite(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
    }
}
