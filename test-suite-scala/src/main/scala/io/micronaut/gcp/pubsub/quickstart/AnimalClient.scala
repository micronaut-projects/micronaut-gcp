package io.micronaut.gcp.pubsub.quickstart

// tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
// end::imports[]

// tag::clazz[]
@PubSubClient // <1>
trait AnimalClient:

  @Topic("animals") // <2>
  def send(data: Array[Byte]): Unit // <3>
// end::clazz[]
