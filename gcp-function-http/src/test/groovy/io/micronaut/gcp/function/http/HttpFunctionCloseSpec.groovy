package io.micronaut.gcp.function.http

import spock.lang.Specification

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
}
