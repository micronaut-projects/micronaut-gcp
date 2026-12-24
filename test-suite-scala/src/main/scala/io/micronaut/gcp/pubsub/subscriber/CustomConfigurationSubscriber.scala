package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.Subscription
import io.micronaut.gcp.pubsub.support.Animal
// end::imports[]

// There are currently no tests for this class. It is disabled in the test environment
// in order to prevent clashes with other subscribers.
@Requires(notEnv = Array("test"))
// tag::clazz[]
@PubSubListener
class CustomConfigurationSubscriber:

  @Subscription(value = "animals", configuration = "custom") // <1>
  def onMessage(animal: Animal): Unit =
    ()
// end::clazz[]
