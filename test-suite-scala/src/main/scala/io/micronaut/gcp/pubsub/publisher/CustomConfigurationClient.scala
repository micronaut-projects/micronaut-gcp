package io.micronaut.gcp.pubsub.publisher

// tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
// end::imports[]

// tag::clazz[]
@PubSubClient
trait CustomConfigurationClient:

  @Topic(value = "animals", configuration = "batching") // <1>
  def batchSend(animal: Animal): Unit

  @Topic(value = "animals", configuration = "immediate") // <2>
  def send(animal: Animal): Unit
// end::clazz[]
