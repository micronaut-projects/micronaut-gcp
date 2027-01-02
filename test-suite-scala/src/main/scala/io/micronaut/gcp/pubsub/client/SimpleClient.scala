package io.micronaut.gcp.pubsub.client

// tag::imports[]
import com.google.pubsub.v1.PubsubMessage
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
// end::imports[]

// tag::clazz[]
@PubSubClient // <1>
trait SimpleClient:

  @Topic("animals")
  def send(message: PubsubMessage): Unit // <2>

  @Topic("animals")
  def send(data: Array[Byte]): Unit // <3>

  @Topic("animals")
  def send(animal: Animal): Unit // <4>
// end::clazz[]
