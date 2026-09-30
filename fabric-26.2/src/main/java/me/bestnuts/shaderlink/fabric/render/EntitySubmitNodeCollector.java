package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;

final class EntitySubmitNodeCollector extends EntityModelSubmitInterceptor implements SubmitNodeCollector {

    private final SubmitNodeCollector root;

    EntitySubmitNodeCollector(
            SubmitNodeCollector delegate,
            EntityModelSubmission submission
    ) {
        super(delegate, submission);
        this.root = delegate;
    }

    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return new EntityOrderedSubmitNodeCollector(root.order(order), submission());
    }
}
