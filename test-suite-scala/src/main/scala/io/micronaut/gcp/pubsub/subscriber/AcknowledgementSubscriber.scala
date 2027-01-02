package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.Subscription
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.messaging.Acknowledgement
import reactor.core.publisher.Mono
// end::imports[]

@Requires(property = "spec.name", value = "AcknowledgementSubscriberTest")
// tag::clazz[]
@PubSubListener
class AcknowledgementSubscriber(messageProcessor: MessageProcessor):

  @Subscription("animals")
  def onMessage(animal: Animal, acknowledgement: Acknowledgement): Unit =
    if messageProcessor.handleAnimalMessage(animal).block() then
      acknowledgement.ack()
    else
      acknowledgement.nack()

  @Subscription("animals-async")
  def onReactiveMessage(animal: Mono[Animal], acknowledgement: Acknowledgement): Mono[Boolean] =
    animal.flatMap(messageProcessor.handleAnimalMessage(_))
      .doOnNext: handled =>
        if handled then
          acknowledgement.ack()
        else
          acknowledgement.nack()
// end::clazz[]
