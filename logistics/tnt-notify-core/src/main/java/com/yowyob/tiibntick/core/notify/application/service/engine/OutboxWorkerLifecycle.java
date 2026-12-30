package com.yowyob.tiibntick.core.notify.application.service.engine;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

/** Runs {@link OutboxProcessor#runOnce()} every few seconds for as long as the application runs. */
public class OutboxWorkerLifecycle implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(OutboxWorkerLifecycle.class);

    private final OutboxProcessor processor;
    private final Duration every;
    private volatile Disposable running;

    public OutboxWorkerLifecycle(OutboxProcessor processor, Duration every) {
        this.processor = processor;
        this.every = every;
    }

    @Override
    public void start() {
        running = Flux.interval(every, every).onBackpressureDrop()
                .concatMap(tick -> processor.runOnce()
                        .doOnNext(p -> {
                            if (p.delivered() + p.retried() + p.held() + p.digests() + p.fallbacks() > 0) {
                                log.info("Notification worker: {}", p);
                            }
                        })
                        .onErrorResume(e -> {
                            log.error("Notification worker pass failed: {}", e.toString());
                            return reactor.core.publisher.Mono.empty();
                        }), 1)
                .subscribe();
        log.info("Notification worker started (every {} s)", every.toSeconds());
    }

    @Override
    public void stop() {
        Disposable d = running;
        if (d != null) {
            d.dispose();
        }
    }

    @Override
    public boolean isRunning() {
        Disposable d = running;
        return d != null && !d.isDisposed();
    }
}
