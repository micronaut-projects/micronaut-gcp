package io.micronaut.gcp.pubsub.bind

import com.google.api.gax.core.CredentialsProvider
import com.google.api.gax.rpc.TransportChannelProvider
import com.google.pubsub.v1.ProjectSubscriptionName
import io.micronaut.context.BeanContext
import spock.lang.Specification

class DefaultSubscriberFactoryRemovalSpec extends Specification {

    void "the default factory declares that it removes its subscribers, and removing one it does not hold does nothing"() {
        given:
        DefaultSubscriberFactory factory = new DefaultSubscriberFactory(Mock(TransportChannelProvider), Mock(CredentialsProvider), Mock(BeanContext))

        when:
        factory.removeSubscriber(ProjectSubscriptionName.of("test-project", "unknown"))

        then:
        noExceptionThrown()
        factory.supportsSubscriberRemoval()
    }

    void "a subclass, which may create its subscribers in a way of its own, does not inherit the declaration"() {
        given:
        DefaultSubscriberFactory subclass = new DefaultSubscriberFactory(Mock(TransportChannelProvider), Mock(CredentialsProvider), Mock(BeanContext)) {
        }

        expect:
        !subclass.supportsSubscriberRemoval()
    }
}
