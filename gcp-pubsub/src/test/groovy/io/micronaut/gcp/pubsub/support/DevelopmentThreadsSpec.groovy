package io.micronaut.gcp.pubsub.support

import spock.lang.Specification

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
}
