package io.micronaut.gcp.pubsub.subscriber

import io.micronaut.context.annotation.Requires
//tag::imports[]
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.Subscription
import io.micronaut.gcp.pubsub.exception.PubSubMessageReceiverException
import io.micronaut.gcp.pubsub.exception.PubSubMessageReceiverExceptionHandler
import io.micronaut.gcp.pubsub.support.Animal
// end::imports[]

@Requires(property = "spec.name", value = "ErrorHandlingSubscriberTest")
// tag::clazz[]
@PubSubListener
class ErrorHandlingSubscriber extends PubSubMessageReceiverExceptionHandler: // <1>

  @Subscription("animals")
  def onMessage(animal: Animal): Unit =
    throw RuntimeException("error")

  override def handle(exception: PubSubMessageReceiverException): Unit = // <2>
    val listener = exception.getListener // <3>
    val state = exception.getState // <4>
    val originalMessage = state.getPubsubMessage
    val contentType = state.getContentType
    // some logic
    state.getAckReplyConsumer.ack() // <5>
// end::clazz[]
