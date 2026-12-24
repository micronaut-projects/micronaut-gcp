package io.micronaut.gcp.pubsub.publisher

// tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.messaging.annotation.MessageHeader
// end::imports[]

// tag::clazz[]
@PubSubClient
@MessageHeader(name = "application-name", value = "petclinic") // <1>
trait CustomHeadersClient:

  @MessageHeader(name = "status", value = "healthy") // <2>
  @Topic("animals")
  def sendWithStaticHeaders(animal: Animal): Unit

  @Topic("animals")
  def sendWithDynamicHeaders(animal: Animal, @MessageHeader(name = "code") code: Int): Unit // <3>
// end::clazz[]
