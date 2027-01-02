package io.micronaut.gcp.pubsub.quickstart

import io.micronaut.context.annotation.Requires
//tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubListener
// end::imports[]
//tag::pushimport[]
import io.micronaut.gcp.pubsub.annotation.PushSubscription
//end::pushimport[]
//tag::pullimport[]
import io.micronaut.gcp.pubsub.annotation.Subscription
//end::pullimport[]

// There are currently no tests for this class. It is disabled in the test environment
// in order to prevent clashes with other subscribers.
@Requires(notEnv = Array("test"))
// tag::clazz[]
@PubSubListener // <1>
class AnimalListener:

// end::clazz[]
// tag::pull[]
  @Subscription("animals") // <2>
  def onMessage(data: Array[Byte]): Unit = // <3>
    println("Message received")
// end::pull[]

// tag::push[]
  @PushSubscription("animals-push") // <2>
  def onPushMessage(data: Array[Byte]): Unit = // <3>
    println("Message received")
// end::push[]
// tag::clazzend[]
// end::clazzend[]
