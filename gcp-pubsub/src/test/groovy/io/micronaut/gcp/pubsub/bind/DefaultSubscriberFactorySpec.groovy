package io.micronaut.gcp.pubsub.bind

import com.google.api.core.ApiService.State
import com.google.api.gax.core.CredentialsProvider
import com.google.api.gax.rpc.TransportChannelProvider
import com.google.cloud.pubsub.v1.MessageReceiver
import com.google.cloud.pubsub.v1.Subscriber
import com.google.pubsub.v1.ProjectSubscriptionName
import io.micronaut.context.BeanContext
import io.micronaut.core.order.Ordered
import io.micronaut.gcp.pubsub.exception.PubSubListenerException
import io.micronaut.runtime.graceful.GracefulShutdownConfiguration
import spock.lang.Specification

import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class DefaultSubscriberFactorySpec extends Specification {

    DefaultSubscriberFactory factory = new DefaultSubscriberFactory(
            Mock(TransportChannelProvider),
            Mock(CredentialsProvider),
            Mock(BeanContext)
    )
    GracefulShutdownConfiguration configuration = new GracefulShutdownConfiguration()
    SubscriberGracefulShutdown gracefulShutdown = new SubscriberGracefulShutdown(factory, configuration)

    private void register(String name, Subscriber subscriber) {
        factory.@subscribers.put(ProjectSubscriptionName.of("test-project", name), subscriber)
    }

    void "subscribers shut down gracefully before executors"() {
        expect:
        gracefulShutdown.order == Ordered.HIGHEST_PRECEDENCE + 100
    }

    void "graceful shutdown stops a subscriber once when it is #state"() {
        given:
        def subscriber = Mock(Subscriber)
        register("test-subscription", subscriber)

        when:
        def shutdown = gracefulShutdown.shutdownGracefully()
        factory.close()

        then:
        shutdown.toCompletableFuture().done
        _ * subscriber.state() >> state
        1 * subscriber.stopAsync() >> subscriber
        1 * subscriber.awaitTerminated(_, _)
        0 * subscriber._

        where:
        state << [State.STARTING, State.RUNNING, State.STOPPING]
    }

    void "a subscriber that outlasts the grace period does not hold up shutdown"() {
        given:
        configuration.gracePeriod = Duration.ofMillis(50)
        def stuck = Mock(Subscriber)
        def other = Mock(Subscriber)
        register("stuck", stuck)
        register("other", other)

        when:
        def shutdown = gracefulShutdown.shutdownGracefully()

        then: "both are told to stop"
        _ * stuck.state() >> State.RUNNING
        _ * other.state() >> State.RUNNING
        1 * stuck.stopAsync() >> stuck
        1 * other.stopAsync() >> other

        then: "the wait is limited to the grace period"
        1 * stuck.awaitTerminated({ it <= 50_000_000L }, TimeUnit.NANOSECONDS) >> { throw new TimeoutException() }
        1 * other.awaitTerminated({ it <= 50_000_000L }, TimeUnit.NANOSECONDS)
        shutdown.toCompletableFuture().done
    }

    void "subscribers that have not stopped are reported as active tasks"() {
        given:
        State.values().each { value -> register(value.name(), Stub(Subscriber) { state() >> value }) }

        expect:
        gracefulShutdown.reportActiveTasks() == OptionalLong.of(4)
    }

    void "no subscriber can be created once shutdown has started"() {
        given:
        gracefulShutdown.shutdownGracefully()

        when:
        factory.createSubscriber(new SubscriberFactoryConfig(
                ProjectSubscriptionName.of("test-project", "test-subscription"),
                Mock(MessageReceiver),
                "default",
                "scheduled"
        ))

        then:
        PubSubListenerException e = thrown()
        e.message == "Cannot create subscriber after shutdown has been initiated"
    }
}
