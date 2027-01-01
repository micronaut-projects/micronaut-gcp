package io.micronaut.gcp.function.http

import io.micronaut.context.ApplicationContext
import spock.lang.Specification
import spock.util.concurrent.PollingConditions

import java.lang.ref.WeakReference
import java.lang.reflect.Field

class HttpFunctionCloseSpec extends Specification {

    void "closing the function removes the shutdown hook that holds its context"() {
        given:
        def function = new HttpFunction()
        Thread hook = function.@shutdownHook

        expect:
        hook != null

        when:
        function.close()

        then:
        !function.applicationContext.running
        function.@shutdownHook == null
        // false: the hook was already removed, so the closed context is no longer reachable from it
        !Runtime.getRuntime().removeShutdownHook(hook)
    }

    void "a closed function and its context are not kept reachable"() {
        given: "a function built with the default constructor, which builds its own context, and closed"
        WeakReference<HttpFunction> function = closedFunction()

        expect: "nothing, such as a shutdown hook, holds them any more"
        new PollingConditions(timeout: 10).eventually {
            System.gc()
            assert function.get() == null
        }
    }

    void "the hook is registered as the context is built, so that a context whose startup fails is closed too"() {
        given:
        Thread[] hookAtStartup = new Thread[1]
        HttpFunction function = new HttpFunction() {
            @Override
            protected void startThis(ApplicationContext applicationContext) {
                hookAtStartup[0] = hookOf(this)
                super.startThis(applicationContext)
            }
        }

        expect: "one hook, there before the context started, which closing the function removes"
        hookAtStartup[0] != null
        hookAtStartup[0].is(hookOf(function))

        when:
        function.close()

        then:
        !Runtime.getRuntime().removeShutdownHook(hookAtStartup[0])
    }

    private static Thread hookOf(HttpFunction function) {
        Field field = HttpFunction.getDeclaredField("shutdownHook")
        field.accessible = true
        return (Thread) field.get(function)
    }

    private static WeakReference<HttpFunction> closedFunction() {
        HttpFunction function = new HttpFunction()
        function.close()
        return new WeakReference<>(function)
    }
}
