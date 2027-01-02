package io.micronaut.gcp.pubsub.ordering

//tag::imports[]
import io.micronaut.gcp.pubsub.support.Order
import jakarta.inject.Singleton
//end::imports[]

//tag::clazz[]
@Singleton
class OrderService(client: OrderClient):

  def placeOrder(): Unit =
    val order = Order(100, "GOOG")
    client.send(order, order.symbol)
//end::clazz[]
