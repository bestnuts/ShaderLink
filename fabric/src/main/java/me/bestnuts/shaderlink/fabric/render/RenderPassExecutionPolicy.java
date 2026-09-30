package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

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

    public RenderPassExecutionPolicy(ShaderPackState shaderPackState) {
        this(shaderPackState, false);
    }

    public RenderPassExecutionPolicy(ShaderPackState shaderPackState, boolean batchWorldItems) {
        this.shaderPackState = Objects.requireNonNull(shaderPackState, "shaderPackState");
        this.batchWorldItems = batchWorldItems;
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
                && displayContext != ItemDisplayContext.GUI;
    }

    public boolean capturesAvatarDepth() {
        return replaysItemAfterComposite(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
    }
}
