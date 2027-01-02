package io.micronaut.gcp.pubsub.bind

import io.micronaut.context.annotation.Requires
//tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.Subscription
import io.micronaut.gcp.pubsub.support.Animal
//end::imports[]

@Requires(property = "spec.name", value = "CustomBindingSubscriberTest")
// tag::clazz[]
@PubSubListener
class CustomBindingSubscriber:

  @Subscription("animals")
  def onMessage(animal: Animal, @MessagePublishTime publishTime: Long): Unit = // <1>
    ()
// end::clazz[]
