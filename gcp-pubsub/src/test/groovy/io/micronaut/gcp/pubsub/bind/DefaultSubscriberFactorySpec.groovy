package io.micronaut.gcp.pubsub.bind

import com.google.api.core.ApiService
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
import spock.util.concurrent.PollingConditions

import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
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
        def stuck = Mock(Subscriber) { _ * state() >> State.RUNNING }
        def other = Mock(Subscriber) { _ * state() >> State.RUNNING }
        ApiService.Listener listener = null
        register("stuck", stuck)
        register("other", other)

        when:
        def shutdown = gracefulShutdown.shutdownGracefully()

        then: "both are told to stop"
        1 * stuck.stopAsync() >> stuck
        1 * other.stopAsync() >> other

        then: "the wait is limited to the grace period"
        1 * stuck.awaitTerminated({ it <= 50_000_000L }, TimeUnit.NANOSECONDS) >> { throw new TimeoutException() }
        1 * other.awaitTerminated({ it <= 50_000_000L }, TimeUnit.NANOSECONDS)
        1 * stuck.addListener(_, _) >> { args -> listener = args[0] }

        and: "the shutdown is not reported as complete yet"
        !shutdown.toCompletableFuture().done

        when: "the shutdown is requested again"
        def repeated = gracefulShutdown.shutdownGracefully()

        then: "it isn't reported as complete either, and the subscribers aren't stopped twice"
        0 * stuck.stopAsync()
        0 * other.stopAsync()
        !repeated.toCompletableFuture().done

        when:
        end.call(listener)

        then:
        shutdown.toCompletableFuture().done
        repeated.toCompletableFuture().done

        where:
        end << [
                { ApiService.Listener l -> l.terminated(State.STOPPING) },
                { ApiService.Listener l -> l.failed(State.STOPPING, new IllegalStateException()) }
        ]
    }

    void "a shutdown request that overlaps with the first one waits for it"() {
        given:
        def draining = new CountDownLatch(1)
        def stopped = new CountDownLatch(1)
        def subscriber = Mock(Subscriber) { _ * state() >> State.RUNNING }
        register("test-subscription", subscriber)

        when: "the first request is still waiting for the subscriber"
        def first = CompletableFuture.supplyAsync { gracefulShutdown.shutdownGracefully() }
        boolean waiting = draining.await(10, TimeUnit.SECONDS)
        def returned = new CompletableFuture<Object>()
        def second = Thread.start { returned.complete(gracefulShutdown.shutdownGracefully()) }
        new PollingConditions(timeout: 10).eventually { assert second.state == Thread.State.BLOCKED }
        boolean returnedEarly = returned.done
        stopped.countDown()

        then:
        1 * subscriber.stopAsync() >> subscriber
        1 * subscriber.awaitTerminated(_, _) >> {
            draining.countDown()
            stopped.await(10, TimeUnit.SECONDS)
        }
        waiting
        !returnedEarly
        first.get(10, TimeUnit.SECONDS).toCompletableFuture().done
        returned.get(10, TimeUnit.SECONDS).toCompletableFuture().done
    }

    void "a subscriber that can't be stopped does not fail the shutdown of the others"() {
        given:
        def broken = Mock(Subscriber) { _ * state() >> State.RUNNING }
        def other = Mock(Subscriber) { _ * state() >> State.RUNNING }
        register("broken", broken)
        register("other", other)

        when:
        def shutdown = gracefulShutdown.shutdownGracefully()

        then:
        1 * broken.stopAsync() >> { throw new IllegalStateException("broken") }
        1 * other.stopAsync() >> other
        1 * other.awaitTerminated(_, _)
        shutdown.toCompletableFuture().get(10, TimeUnit.SECONDS) == null
    }

    void "a subscriber that stops just after the grace period completes the shutdown"() {
        given:
        def subscriber = Mock(Subscriber)
        register("late", subscriber)

        when:
        def shutdown = gracefulShutdown.shutdownGracefully()

        then:
        1 * subscriber.awaitTerminated(_, _) >> { throw new TimeoutException() }
        1 * subscriber.addListener(_, _)
        subscriber.state() >>> [State.RUNNING, State.TERMINATED]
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
