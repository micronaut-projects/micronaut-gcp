package io.micronaut.gcp.pubsub.publisher

// tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
import reactor.core.publisher.Mono
// end::imports[]

// tag::clazz[]
@PubSubClient
trait CustomReturnClient:

  @Topic("animals")
  def send(animal: Animal): Unit // <1>

  @Topic("animals")
  def sendWithId(animal: Animal): String // <2>

  @Topic("animals")
  def sendReactive(animal: Animal): Mono[String] // <3>
// end::clazz[]
