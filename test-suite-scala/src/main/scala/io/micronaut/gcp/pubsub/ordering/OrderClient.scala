package io.micronaut.gcp.pubsub.ordering

// tag::imports[]
import io.micronaut.gcp.pubsub.annotation.OrderingKey
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Order
// end::imports[]

// tag::clazz[]
@PubSubClient
trait OrderClient:

  @Topic(value = "orders", endpoint = "us-central1-pubsub.googleapis.com:443") // <1>
  def send(order: Order, @OrderingKey key: String): Unit // <2>
// end::clazz[]
