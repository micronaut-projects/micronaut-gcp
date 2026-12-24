package io.micronaut.gcp.pubsub.client

// tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
// end::imports[]

// tag::clazz[]
@PubSubClient
trait MultipleProjectClient:

  @Topic("animals")
  def sendUS(animal: Animal): Unit // <1>

  @Topic("projects/eu-project/topics/animals")
  def sendEU(animal: Animal): Unit // <2>
// end::clazz[]
