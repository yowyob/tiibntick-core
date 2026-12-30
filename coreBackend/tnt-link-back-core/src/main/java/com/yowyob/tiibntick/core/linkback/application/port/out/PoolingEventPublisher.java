package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;

/** Tells Go and the relay-point platform that something happened to a pooling suggestion. Best effort. */
public interface PoolingEventPublisher {

    /** {@code eventType} is PoolingSuggested, PoolingAccepted, PoolingDeclined, PoolingDeposited, PoolingCompleted, PoolingCancelled or PoolingExpired. */
    void publish(String eventType, PoolingSuggestion suggestion);
}
