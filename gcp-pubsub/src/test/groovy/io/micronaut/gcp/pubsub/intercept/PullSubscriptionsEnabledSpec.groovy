package io.micronaut.gcp.pubsub.intercept

import com.google.cloud.pubsub.v1.SubscriberInterface
import io.micronaut.context.ApplicationContext
import io.micronaut.context.annotation.Replaces
import io.micronaut.context.annotation.Requires
import io.micronaut.context.env.Environment
import io.micronaut.context.exceptions.ConfigurationException
import io.micronaut.gcp.GoogleCloudConfiguration
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.Subscription
import io.micronaut.gcp.pubsub.bind.SubscriberFactory
import io.micronaut.gcp.pubsub.bind.SubscriberFactoryConfig
import jakarta.inject.Singleton
import spock.lang.Specification

class PullSubscriptionsEnabledSpec extends Specification {

    void "a subscriber is created with #configuration"() {
        given:
        ApplicationContext context = ApplicationContext.run([
                "spec.name"    : "PullSubscriptionsEnabledSpec",
                "gcp.projectId": "test-project"
        ] + configuration)

        expect:
        context.getBean(RecordingSubscriberFactory).subscriptions == ["projects/test-project/subscriptions/orders"]

        cleanup:
        context.close()

        where:
        configuration << [[:], ["gcp.pubsub.pull.enabled": true]]
    }

    void "no subscriber is created and no project ID is needed when pull subscriptions are disabled with #disabled"() {
        given:
        ApplicationContext context = ApplicationContext.run([
                "spec.name"              : "PullSubscriptionsEnabledSpec",
                "gcp.pubsub.pull.enabled": disabled
        ])

        expect:
        context.getBean(OrdersListener)
        context.getBean(RecordingSubscriberFactory).subscriptions.empty

        cleanup:
        context.close()

        where:
        disabled << [false, "false", "FALSE"]
    }

    @PubSubListener
    @Requires(property = "spec.name", value = "PullSubscriptionsEnabledSpec")
    static class OrdersListener {

        @Subscription("orders")
        void onMessage(byte[] data) {
        }
    }

    @Singleton
    @Replaces(SubscriberFactory)
    @Requires(property = "spec.name", value = "PullSubscriptionsEnabledSpec")
    static class RecordingSubscriberFactory implements SubscriberFactory {

        final List<String> subscriptions = []

        @Override
        SubscriberInterface createSubscriber(SubscriberFactoryConfig config) {
            subscriptions << config.subscriptionName.toString()
            return null
        }
    }

    /**
     * Has no project ID unless one is configured, whatever the environment of the test provides.
     */
    @Singleton
    @Replaces(GoogleCloudConfiguration)
    @Requires(property = "spec.name", value = "PullSubscriptionsEnabledSpec")
    static class NoDefaultProject extends GoogleCloudConfiguration {

        private final String configured

        NoDefaultProject(Environment environment) {
            configured = environment.getProperty("gcp.project-id", String).orElse(null)
        }

        @Override
        String getProjectId() {
            if (configured == null) {
                throw new ConfigurationException(NO_PROJECT_ID_MESSAGE)
            }
            return configured
        }
    }
}
