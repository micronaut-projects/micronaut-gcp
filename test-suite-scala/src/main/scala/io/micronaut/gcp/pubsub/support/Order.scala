package io.micronaut.gcp.pubsub.support

import io.micronaut.serde.annotation.Serdeable

@Serdeable
case class Order(quantity: Int, symbol: String)
