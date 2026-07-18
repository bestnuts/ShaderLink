package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.OrderedSubmitNodeCollector;

final class EntityOrderedSubmitNodeCollector extends EntityModelSubmitInterceptor {

    EntityOrderedSubmitNodeCollector(
            OrderedSubmitNodeCollector delegate,
            EntityModelSubmission submission
    ) {
        super(delegate, submission);
    }
}
