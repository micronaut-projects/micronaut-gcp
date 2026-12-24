package io.micronaut.gcp.pubsub.publisher

// tag::imports[]
import com.google.pubsub.v1.PubsubMessage
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.http.MediaType
// end::imports[]

// tag::clazz[]
@PubSubClient
trait CustomSerDesClient:

  @Topic("animals") // <1>
  def send(pubsubMessage: PubsubMessage): Unit

  @Topic("animals") // <2>
  def send(data: Array[Byte]): Unit

  @Topic(value = "animals", contentType = MediaType.IMAGE_GIF) // <3>
  def sendWithCustomType(data: Array[Byte]): Unit

  @Topic("animals") // <4>
  def send(animal: Animal): Unit

  @Topic(value = "animals", contentType = MediaType.APPLICATION_XML) // <5>
  def sendWithCustomType(animal: Animal): Unit
// end::clazz[]
