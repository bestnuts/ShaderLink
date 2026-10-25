package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import net.minecraft.world.item.ItemDisplayContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderPassExecutionPolicyTest {

    @Test
    void allowsEveryPassWithoutAnActiveShaderPack() {
        RenderPassExecutionPolicy policy = new RenderPassExecutionPolicy(() -> false);

        for (RenderPassType type : RenderPassType.values()) {
            assertTrue(policy.allows(type));
            assertFalse(policy.replaysAfterComposite(type));
        }
        for (ItemDisplayContext context : ItemDisplayContext.values()) {
            assertTrue(policy.allowsItem(context));
            assertFalse(policy.replaysItemAfterComposite(context));
        }
        assertFalse(policy.capturesAvatarDepth());
    }

    @Test
    void neverReplaysOnANonOpenGlBackend() {
        RenderPassExecutionPolicy batching = new RenderPassExecutionPolicy(() -> false, true, () -> false);
        RenderPassExecutionPolicy shaderPack = new RenderPassExecutionPolicy(() -> true, true, () -> false);

        for (ItemDisplayContext context : ItemDisplayContext.values()) {
            assertTrue(batching.allowsItem(context));
            assertFalse(batching.replaysItemAfterComposite(context));
            assertFalse(shaderPack.replaysItemAfterComposite(context));
        }
        for (RenderPassType type : RenderPassType.values()) {
            assertFalse(shaderPack.replaysAfterComposite(type));
        }
        assertFalse(batching.capturesAvatarDepth());
        assertFalse(shaderPack.capturesAvatarDepth());
    }

    @Test
    void batchesWorldItemsOnOpenGl() {
        RenderPassExecutionPolicy policy = new RenderPassExecutionPolicy(() -> false, true, () -> true);

        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.GROUND));
        assertFalse(policy.replaysItemAfterComposite(ItemDisplayContext.GUI));
    }

    @Test
    void routesEntityToReplayAndAllowsScreenSpacePassesWithAnActiveShaderPack() {
        RenderPassExecutionPolicy policy = new RenderPassExecutionPolicy(() -> true);

        assertTrue(policy.allows(RenderPassType.GUI));
        assertTrue(policy.allows(RenderPassType.GUI_TEXTURED));
        assertTrue(policy.allows(RenderPassType.TEXT));
        assertTrue(policy.allows(RenderPassType.FULLSCREEN));
        assertFalse(policy.allows(RenderPassType.TERRAIN));
        assertFalse(policy.allows(RenderPassType.BLOCK));
        assertFalse(policy.allows(RenderPassType.ENTITY));
        assertTrue(policy.replaysAfterComposite(RenderPassType.ENTITY));
        assertTrue(policy.replaysAfterComposite(RenderPassType.LINE));
        assertFalse(policy.allows(RenderPassType.LINE));
        assertFalse(policy.replaysAfterComposite(RenderPassType.BLOCK));
        assertFalse(policy.replaysAfterComposite(RenderPassType.ITEM));
        assertTrue(policy.replaysAfterComposite(RenderPassType.PARTICLE));
        assertFalse(policy.allows(RenderPassType.ITEM));
        assertFalse(policy.allows(RenderPassType.PARTICLE));
        assertTrue(policy.allowsItem(ItemDisplayContext.GUI));
        assertFalse(policy.replaysItemAfterComposite(ItemDisplayContext.GUI));
        assertFalse(policy.allowsItem(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND));
        assertFalse(policy.allowsItem(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND));
        assertFalse(policy.allowsItem(ItemDisplayContext.GROUND));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.GROUND));
        assertFalse(policy.allowsItem(ItemDisplayContext.FIXED));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.FIXED));
        assertTrue(policy.capturesAvatarDepth());
    }

    @Test
    void batchesWorldItemsWithAnOptimizedRendererAndNoShaderPack() {
        RenderPassExecutionPolicy policy = new RenderPassExecutionPolicy(() -> false, true);

        assertFalse(policy.replaysItemAfterComposite(ItemDisplayContext.GUI));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.GROUND));
        assertTrue(policy.replaysItemAfterComposite(ItemDisplayContext.FIXED));
        assertTrue(policy.capturesAvatarDepth());
    }

    @Test
    void doesNotCaptureGeometryDuringAnIrisShadowPass() {
        ShaderPackState shadowPass = new ShaderPackState() {
            @Override
            public boolean active() {
                return true;
            }

            @Override
            public boolean renderingShadowPass() {
                return true;
            }
        };
        RenderPassExecutionPolicy policy = new RenderPassExecutionPolicy(shadowPass);

        assertFalse(policy.replaysAfterComposite(RenderPassType.ENTITY));
        assertFalse(policy.replaysAfterComposite(RenderPassType.LINE));
        assertFalse(policy.replaysAfterComposite(RenderPassType.PARTICLE));
        assertFalse(policy.replaysItemAfterComposite(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND));
        assertFalse(policy.replaysItemAfterComposite(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND));
        assertFalse(policy.replaysItemAfterComposite(ItemDisplayContext.GROUND));
        assertFalse(policy.replaysItemAfterComposite(ItemDisplayContext.FIXED));
        assertFalse(policy.capturesAvatarDepth());
        assertEquals(RenderPassExecutionPolicy.SHADOW_PASS_REASON, policy.skipReason());
    }

    @Test
    void reportsAnActiveShaderPackOutsideTheShadowPass() {
        assertEquals(
                RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON,
                new RenderPassExecutionPolicy(() -> true).skipReason()
        );
    }
}
