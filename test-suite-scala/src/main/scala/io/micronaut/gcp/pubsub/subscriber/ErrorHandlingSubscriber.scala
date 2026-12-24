package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.exception.PubSubMessageReceiverException
import io.micronaut.gcp.pubsub.exception.PubSubMessageReceiverExceptionHandler
import io.micronaut.gcp.pubsub.support.Animal
// end::imports[]

// There are currently no tests for this class. It is disabled in the test environment
// in order to prevent clashes with other subscribers.
@Requires(notEnv = Array("test"))
// tag::clazz[]
@PubSubListener
class ErrorHandlingSubscriber extends PubSubMessageReceiverExceptionHandler: // <1>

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
