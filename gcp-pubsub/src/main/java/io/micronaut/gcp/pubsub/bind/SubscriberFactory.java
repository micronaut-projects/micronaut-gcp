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

import com.google.cloud.pubsub.v1.SubscriberInterface;
import com.google.pubsub.v1.ProjectSubscriptionName;
import io.micronaut.core.annotation.Experimental;

/**
 * Factory to create {@link SubscriberInterface} using default configurations.
 *
 * @author Vinicius Carvalho
 * @since 2.0.0
 */
public interface SubscriberFactory {
    /**
     * Creates an {@link SubscriberInterface} implementation and register the receiver to it. Implementations should also
     * handle start/stop life cycle events.
     * @param config Configuration to create {@link com.google.cloud.pubsub.v1.Subscriber} instances.
     * @return An implementation of SubscriberInterface
     */
    SubscriberInterface createSubscriber(SubscriberFactoryConfig config);

    /**
     * Stops the subscriber created for a subscription, if any, and forgets it, so that a subscriber can be created for
     * the subscription again. Development mode calls it to restart the subscribers in place, and only when the factory
     * {@linkplain #supportsSubscriberRemoval() supports it}: otherwise the subscribers stay as they are until the
     * application restarts. It may change or go in a later release.
     *
     * @param subscriptionName The subscription
     * @since 6.3.0
     */
    @Experimental
    default void removeSubscriber(ProjectSubscriptionName subscriptionName) {
        // a factory that keeps no subscribers has none to remove
    }

    /**
     * Whether {@link #removeSubscriber(ProjectSubscriptionName)} stops the subscriber created for a subscription. A
     * factory that implements the removal returns {@code true}; with the default, development mode keeps the
     * subscribers until the application restarts rather than create a second one next to a subscriber still running.
     * It may change or go in a later release.
     *
     * @return Whether the factory removes its subscribers
     * @since 6.3.0
     */
    @Experimental
    default boolean supportsSubscriberRemoval() {
        return false;
    }
}
