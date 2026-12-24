package io.micronaut.gcp.pubsub;

import com.google.api.core.ApiFutures;
import com.google.cloud.pubsub.v1.SubscriberInterface;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.gcp.pubsub.bind.DefaultSubscriberFactory;
import io.micronaut.gcp.pubsub.bind.SubscriberFactory;
import io.micronaut.gcp.pubsub.support.DefaultPublisherFactory;
import io.micronaut.gcp.pubsub.support.PublisherFactory;
import jakarta.inject.Singleton;
import org.mockito.Mockito;

/**
 * Publishers and subscribers that use the {@link MockPubSubEngine} and not Google Cloud.
 */
@Factory
class MockPubSubFactories {

    @Singleton
    @Replaces(DefaultPublisherFactory.class)
    PublisherFactory publisherFactory(MockPubSubEngine engine) {
        return config -> message -> {
            engine.publish(config, message);
            return ApiFutures.immediateFuture(MockPubSubEngine.MESSAGE_ID);
        };
    }

    @Singleton
    @Replaces(DefaultSubscriberFactory.class)
    SubscriberFactory subscriberFactory(MockPubSubEngine engine) {
        return config -> {
            engine.register(config.getSubscriptionName(), config.getReceiver());
            return Mockito.mock(SubscriberInterface.class);
        };
    }
}
