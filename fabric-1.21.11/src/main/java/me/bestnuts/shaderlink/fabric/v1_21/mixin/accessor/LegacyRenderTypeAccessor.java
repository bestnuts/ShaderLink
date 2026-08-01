package me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderType.class)
public interface LegacyRenderTypeAccessor {

    @Accessor("state")
    RenderSetup shaderlink$state();
}
