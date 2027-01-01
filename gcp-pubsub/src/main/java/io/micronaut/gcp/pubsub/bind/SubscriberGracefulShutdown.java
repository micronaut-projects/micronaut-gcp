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

import io.micronaut.context.annotation.Requires;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.order.Ordered;
import io.micronaut.runtime.graceful.GracefulShutdownCapable;
import io.micronaut.runtime.graceful.GracefulShutdownConfiguration;
import jakarta.inject.Singleton;

import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Stops the Pub/Sub subscribers when the application shuts down gracefully.
 */
@Internal
@Singleton
@Requires(beans = {DefaultSubscriberFactory.class, GracefulShutdownConfiguration.class})
final class SubscriberGracefulShutdown implements GracefulShutdownCapable, Ordered {

    private final DefaultSubscriberFactory subscriberFactory;
    private final GracefulShutdownConfiguration configuration;

    SubscriberGracefulShutdown(DefaultSubscriberFactory subscriberFactory, GracefulShutdownConfiguration configuration) {
        this.subscriberFactory = subscriberFactory;
        this.configuration = configuration;
    }

    /**
     * Waits here, for at most the grace period, instead of returning a stage that is still pending. The executors that
     * run the listeners and publish their messages begin to shut down as soon as this method returns, and they reject
     * new tasks from then on, so a listener that is still working could not publish any more.
     */
    @Override
    public CompletionStage<?> shutdownGracefully() {
        subscriberFactory.stopSubscribers(configuration.getGracePeriod());
        return CompletableFuture.completedFuture(null);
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
