package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.PushSubscription
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.messaging.Acknowledgement
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
import reactor.core.publisher.Mono
// end::imports[]

@Requires(property = "spec.name", value = "AcknowledgementPushSubscriberTest")
// tag::clazz[]
@PubSubListener
class AcknowledgementPushSubscriber(messageProcessor: MessageProcessor):

  @ExecuteOn(TaskExecutors.BLOCKING)
  @PushSubscription("animals-push")
  def onMessage(animal: Animal, acknowledgement: Acknowledgement): Unit =
    if messageProcessor.handleAnimalMessage(animal).block() then
      acknowledgement.ack()
    else
      acknowledgement.nack()

  @PushSubscription("animals-async-push")
  def onReactiveMessage(animal: Mono[Animal], acknowledgement: Acknowledgement): Mono[Boolean] =
    animal.flatMap(messageProcessor.handleAnimalMessage(_))
      .doOnNext: handled =>
        if handled then
          acknowledgement.ack()
        else
          acknowledgement.nack()
// end::clazz[]
