package io.micronaut.gcp.pubsub.support

import spock.lang.Specification

import java.util.concurrent.CompletionException
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Supplier

class DevelopmentThreadsSpec extends Specification {

    void "what is built outside the application inherits no thread local of the caller, nor do the threads it starts"() {
        given: "a caller that holds a value of its generation in an inheritable thread local"
        InheritableThreadLocal<Object> generationOwned = new InheritableThreadLocal<>()
        generationOwned.set(new Object())
        AtomicReference<Object> seenByWorker = new AtomicReference<>(generationOwned.get())

        when: "it builds something that starts a long-lived worker, as a publisher does"
        Object seenByBuilder = new DevelopmentThreads().outsideTheApplication("test", {
            Thread worker = new Thread({ seenByWorker.set(generationOwned.get()) })
            worker.start()
            worker.join()
            return generationOwned.get()
        } as Supplier<Object>)

        then: "neither the thread that builds it nor the worker holds the value"
        seenByBuilder == null
        seenByWorker.get() == null
        generationOwned.get() != null

        cleanup:
        generationOwned.remove()
    }

    void "a failure of what is built is thrown to the caller as it is"() {
        when:
        new DevelopmentThreads().outsideTheApplication("test", { throw failure } as Supplier<Object>)

        then:
        Throwable thrown = thrown(Throwable)
        thrown.is(failure)

        where:
        failure << [new IllegalArgumentException("built badly"), new StackOverflowError(), new CompletionException(new IOException("joined"))]
    }

    void "a checked exception of what is built is thrown to the caller wrapped"() {
        given: "not a closure coerced to the interface, whose proxy would wrap the exception itself"
        IOException failure = new IOException("not there")
        Supplier<Object> supplier = new Supplier<Object>() {
            @Override
            Object get() {
                throw failure
            }
        }

        when:
        new DevelopmentThreads().outsideTheApplication("test", supplier)

        then:
        IllegalStateException thrown = thrown()
        thrown.cause.is(failure)
    }

    void "the caller waits for what is built even when interrupted, and keeps its interrupt status"() {
        given:
        Thread.currentThread().interrupt()

        when:
        Object built = new DevelopmentThreads().outsideTheApplication("test", {
            Thread.sleep(200)
            return "built"
        } as Supplier<Object>)

        then:
        built == "built"
        Thread.interrupted()
    }

    void "a class that is not there is not initialized"() {
        when:
        new DevelopmentThreads().initialize("example.Missing", DevelopmentThreadsSpec.classLoader)

        then:
        noExceptionThrown()
    }
}
