package me.bestnuts.shaderlink.common.render;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.api.render.RenderRequest;
import me.bestnuts.shaderlink.api.render.RenderTarget;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderSchedulerImplTest {

    @Test
    void drainsRequestsInInsertionOrder() {
        RenderSchedulerImpl scheduler = new RenderSchedulerImpl();
        RenderRequest first = new TestRenderRequest(1);
        RenderRequest second = new TestRenderRequest(2);

        scheduler.enqueue(first);
        scheduler.enqueue(second);

        assertEquals(List.of(first, second), scheduler.drain());
        assertTrue(scheduler.drain().isEmpty());
    }

    @Test
    void rejectsNullRequests() {
        RenderSchedulerImpl scheduler = new RenderSchedulerImpl();

        assertThrows(NullPointerException.class, () -> scheduler.enqueue(null));
    }

    @Test
    void retainsRequestsFromConcurrentProducers() throws Exception {
        int producerCount = 4;
        int requestsPerProducer = 100;
        RenderSchedulerImpl scheduler = new RenderSchedulerImpl();
        ExecutorService executor = Executors.newFixedThreadPool(producerCount);
        List<Future<?>> producers = new ArrayList<>();

        try {
            for (int producer = 0; producer < producerCount; producer++) {
                int producerId = producer;
                producers.add(executor.submit(() -> {
                    int firstId = producerId * requestsPerProducer;
                    for (int offset = 0; offset < requestsPerProducer; offset++) {
                        scheduler.enqueue(new TestRenderRequest(firstId + offset));
                    }
                }));
            }

            for (Future<?> producer : producers) {
                producer.get(5, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        List<RenderRequest> requests = scheduler.drain();
        Set<Integer> requestIds = new HashSet<>();
        requests.forEach(request -> requestIds.add(((TestRenderRequest) request).id()));

        assertEquals(producerCount * requestsPerProducer, requests.size());
        assertEquals(requests.size(), requestIds.size());
    }

    private record TestRenderRequest(int id) implements RenderRequest {

        @Override
        public ShaderPipeline pipeline() {
            return null;
        }

        @Override
        public RenderTarget target() {
            return null;
        }
    }
}
