package me.bestnuts.shaderlink.common.render;

import me.bestnuts.shaderlink.api.render.RenderRequest;
import me.bestnuts.shaderlink.api.render.RenderScheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class RenderSchedulerImpl implements RenderScheduler {

    private final Queue<RenderRequest> pendingRequests = new ConcurrentLinkedQueue<>();

    @Override
    public void enqueue(RenderRequest request) {
        pendingRequests.add(Objects.requireNonNull(request, "request"));
    }

    public List<RenderRequest> drain() {
        List<RenderRequest> requests = new ArrayList<>();
        RenderRequest request;

        while ((request = pendingRequests.poll()) != null) {
            requests.add(request);
        }

        return List.copyOf(requests);
    }

    public int pendingRequestCount() {
        return pendingRequests.size();
    }
}
