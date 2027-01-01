package io.micronaut.gcp.logging

import com.sun.net.httpserver.HttpServer
import spock.lang.Requires
import spock.lang.Specification

import java.util.concurrent.atomic.AtomicInteger

@Requires({ !System.getenv('MICRONAUT_ENVIRONMENTS') && !System.getProperty('micronaut.environments') })
class GoogleCloudPropertyDefinerSpec extends Specification {

    HttpServer server = HttpServer.create(new InetSocketAddress('127.0.0.1', 0), 0)

    AtomicInteger requests = new AtomicInteger()

    void cleanup() {
        server.stop(0)
    }

    void startMetadataServer(int failures) {
        server.createContext('/') { exchange ->
            if (requests.incrementAndGet() <= failures || exchange.requestHeaders.getFirst('Metadata-Flavor') != 'Google') {
                // what a service mesh proxy answers before the sidecar is ready, or a request without the required header
                exchange.sendResponseHeaders(503, -1)
            } else {
                exchange.responseHeaders.add('Metadata-Flavor', 'Google')
                exchange.sendResponseHeaders(200, -1)
            }
            exchange.close()
        }
        server.start()
    }

    GoogleCloudPropertyDefiner definer(int maxAttempts) {
        new LocalDefiner(maxAttempts, "http://127.0.0.1:${server.address.port}")
    }

    void "detects Google Cloud when the metadata server answers after a transient failure"() {
        given:
        startMetadataServer(1)

        expect:
        definer(3).propertyValue == 'CONSOLE_JSON'
        requests.get() == 2
    }

    void "gives up after the configured number of attempts"() {
        given:
        startMetadataServer(5)

        expect:
        definer(2).propertyValue == 'STDOUT'
        requests.get() == 2
    }

    void "a single attempt keeps the previous behaviour"() {
        given:
        startMetadataServer(1)

        expect:
        definer(1).propertyValue == 'STDOUT'
        requests.get() == 1
    }

    void "a metadata host that does not resolve is not retried"() {
        given:
        def definer = new UnresolvableDefiner()

        expect:
        definer.propertyValue == 'STDOUT'
        definer.attempts == 1
    }

    void "a server that is not the metadata server is not Google Cloud"() {
        given:
        server.createContext('/') { exchange ->
            requests.incrementAndGet()
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        server.start()

        expect:
        definer(2).propertyValue == 'STDOUT'
        requests.get() == 2
    }

    void "an interrupt stops the retries and is kept"() {
        given:
        def definer = new InterruptedDefiner()

        when:
        String value = definer.propertyValue
        boolean interrupted = Thread.interrupted()

        then:
        value == 'STDOUT'
        interrupted
        definer.attempts == 1
    }

    static class InterruptedDefiner extends GoogleCloudPropertyDefiner {
        int attempts

        @Override
        HttpURLConnection createConnection(String spec) {
            attempts++
            Thread.currentThread().interrupt()
            throw new ConnectException(spec)
        }
    }

    static class LocalDefiner extends GoogleCloudPropertyDefiner {
        final String url

        LocalDefiner(int maxAttempts, String url) {
            super(maxAttempts, 10)
            this.url = url
        }

        @Override
        HttpURLConnection createConnection(String spec) {
            super.createConnection(url)
        }
    }

    static class UnresolvableDefiner extends GoogleCloudPropertyDefiner {
        int attempts

        UnresolvableDefiner() {
            super(3, 10)
        }

        @Override
        HttpURLConnection createConnection(String spec) {
            attempts++
            throw new UnknownHostException(spec)
        }
    }
}
