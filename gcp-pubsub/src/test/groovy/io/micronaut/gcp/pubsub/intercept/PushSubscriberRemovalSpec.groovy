package io.micronaut.gcp.pubsub.intercept

import com.google.cloud.pubsub.v1.MessageReceiver
import com.google.pubsub.v1.ProjectSubscriptionName
import io.micronaut.context.BeanContext
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.PushSubscription
import io.micronaut.gcp.pubsub.push.PushRequest
import io.micronaut.gcp.pubsub.push.PushSubscriberHandler
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.MutableHttpResponse
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import spock.lang.Specification

import java.util.concurrent.CompletableFuture

@MicronautTest
@Property(name = "spec.name", value = "PushSubscriberRemovalSpec")
@Property(name = "gcp.projectId", value = "test-project")
class PushSubscriberRemovalSpec extends Specification {

    private static final String SUBSCRIPTION = "projects/test-project/subscriptions/removal"

    @Inject
    @Client("/")
    HttpClient pushClient

    @Inject
    PushSubscriberHandler handler

    @Inject
    BeanContext beanContext

    void "the push consumer removes its receivers through the default handler, which declares that it removes them"() {
        given:
        PubSubPushConsumerAdvice processor = beanContext.getBean(PubSubPushConsumerAdvice)

        expect: "a processor that added a receiver it can remove, so development mode may recreate it"
        handler.supportsSubscriberRemoval()
        processor.canRemoveSubscribers()
        !processor.keepsSubscribers()
        push().status() == HttpStatus.OK

        when:
        processor.removeSubscribers()
        push()

        then: "the receiver is gone"
        HttpClientResponseException e = thrown()
        e.status == HttpStatus.NOT_FOUND
    }

    void "a handler that keeps the default removal declares that it removes nothing"() {
        given:
        PushSubscriberHandler legacy = new PushSubscriberHandler() {
            @Override
            CompletableFuture<MutableHttpResponse<Object>> handleRequest(PushRequest pushRequest) {
                return CompletableFuture.completedFuture(HttpResponse.ok())
            }

            @Override
            void addSubscriber(ProjectSubscriptionName projectSubscriptionName, MessageReceiver receiver) {
            }
        }

        when:
        legacy.removeSubscriber(ProjectSubscriptionName.parse(SUBSCRIPTION))

        then:
        noExceptionThrown()
        !legacy.supportsSubscriberRemoval()
    }

    private HttpResponse<?> push() {
        String data = Base64.getEncoder().encodeToString("one".bytes)
        PushRequest request = new PushRequest(SUBSCRIPTION, new PushRequest.PushMessage(Map.of(), data, "1", "2021-02-26T19:13:55.749Z"))
        return pushClient.toBlocking().exchange(HttpRequest.POST("/push", request))
    }

    @Requires(property = "spec.name", value = "PushSubscriberRemovalSpec")
    @PubSubListener
    static class RemovalListener {

        @PushSubscription("removal")
        void receive(byte[] data) {
        }
    }
}
