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
}
