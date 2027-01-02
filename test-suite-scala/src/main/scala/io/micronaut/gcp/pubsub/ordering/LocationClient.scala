package io.micronaut.gcp.pubsub.ordering

// tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
// end::imports[]

// tag::clazz[]
@PubSubClient
trait LocationClient:

  @Topic(value = "animals", endpoint = "europe-west1-pubsub.googleapis.com:443") // <1>
  def send(animal: Animal): Unit
// end::clazz[]
