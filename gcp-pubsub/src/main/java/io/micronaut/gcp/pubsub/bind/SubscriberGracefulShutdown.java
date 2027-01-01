/*
 * Copyright 2017-2020 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.gcp.pubsub.bind;

import com.google.api.core.ApiService;
import com.google.cloud.pubsub.v1.Subscriber;
import io.micronaut.context.annotation.Requires;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.order.Ordered;
import io.micronaut.runtime.graceful.GracefulShutdownCapable;
import io.micronaut.runtime.graceful.GracefulShutdownConfiguration;
import jakarta.inject.Singleton;

import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Stops the Pub/Sub subscribers when the application shuts down gracefully.
 */
@Internal
@Singleton
@Requires(beans = {DefaultSubscriberFactory.class, GracefulShutdownConfiguration.class})
final class SubscriberGracefulShutdown implements GracefulShutdownCapable, Ordered {

    private final DefaultSubscriberFactory subscriberFactory;
    private final GracefulShutdownConfiguration configuration;
    private final AtomicBoolean started = new AtomicBoolean();
    private final CompletableFuture<Void> drained = new CompletableFuture<>();

    SubscriberGracefulShutdown(DefaultSubscriberFactory subscriberFactory, GracefulShutdownConfiguration configuration) {
        this.subscriberFactory = subscriberFactory;
        this.configuration = configuration;
    }

    /**
     * Waits here, for at most the grace period, instead of returning a pending stage right away. The executors that
     * run the listeners and publish their messages begin to shut down as soon as this method returns, and they reject
     * new tasks from then on, so a listener that is still working could not publish any more.
     *
     * <p>Only the first call stops the subscribers. Later calls return right away.</p>
     *
     * @return A stage that completes when all subscribers have stopped, which can be after the grace period. All calls
     * share it, so none of them reports completion while a subscriber is still draining.
     */
    @Override
    public CompletionStage<?> shutdownGracefully() {
        if (started.compareAndSet(false, true)) {
            try {
                CompletableFuture.allOf(subscriberFactory.stopSubscribers(configuration.getGracePeriod()).stream()
                    .map(SubscriberGracefulShutdown::whenEnded)
                    .toArray(CompletableFuture[]::new))
                    .thenRun(() -> drained.complete(null));
            } catch (RuntimeException e) {
                drained.completeExceptionally(e);
            }
        }
        return drained.minimalCompletionStage();
    }

    private static CompletableFuture<Void> whenEnded(Subscriber subscriber) {
        CompletableFuture<Void> ended = new CompletableFuture<>();
        subscriber.addListener(new ApiService.Listener() {
            @Override
            public void terminated(ApiService.State from) {
                ended.complete(null);
            }

            @Override
            public void failed(ApiService.State from, Throwable failure) {
                // it has stopped as well, there is nothing left to wait for
                ended.complete(null);
            }
        }, Runnable::run);
        if (DefaultSubscriberFactory.hasEnded(subscriber)) {
            // it ended before the listener was added, which is not called for that
            ended.complete(null);
        }
        return ended;
    }

    @Override
    public OptionalLong reportActiveTasks() {
        return OptionalLong.of(subscriberFactory.activeSubscribers());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }
}
