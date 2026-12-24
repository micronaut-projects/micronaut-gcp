package io.micronaut.gcp.pubsub.bind

//tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.support.Animal
//end::imports[]

// tag::clazz[]
@PubSubListener
class CustomBindingSubscriber:

  def onMessage(animal: Animal, @MessagePublishTime publishTime: Long): Unit = // <1>
    ()
// end::clazz[]
