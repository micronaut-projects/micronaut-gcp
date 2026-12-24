package io.micronaut.gcp.pubsub.subscriber

import com.google.pubsub.v1.PubsubMessage
import io.micronaut.gcp.pubsub.support.Animal
import reactor.core.publisher.Mono

trait MessageProcessor:

  def handleByteArrayMessage(message: Array[Byte]): Mono[Boolean] = Mono.just(true)

  def handlePubSubMessage(pubsubMessage: PubsubMessage): Mono[Boolean] = Mono.just(true)

  def handleAnimalMessage(message: Animal): Mono[Boolean] = Mono.just(true)
