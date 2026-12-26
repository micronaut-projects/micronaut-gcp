package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.MessageId
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.PushSubscription
import io.micronaut.gcp.pubsub.support.Animal
import reactor.core.publisher.Mono
// end::imports[]

@Requires(property = "spec.name", value = "ReactivePushSubscriberTest")
// tag::clazz[]
@PubSubListener
class ReactivePushSubscriber(messageProcessor: MessageProcessor):

  @PushSubscription("raw-push-subscription") // <1>
  def receiveRaw(data: Mono[Array[Byte]], @MessageId id: String): Mono[Any] =
    data.flatMap(messageProcessor.handleByteArrayMessage(_))

  @PushSubscription("native-push-subscription") // <2>
  def receiveNative(message: Mono[PubsubMessage]): Mono[Any] =
    message.flatMap(messageProcessor.handlePubSubMessage(_))

  @PushSubscription("animals-push") // <3>
  def receivePojo(animal: Mono[Animal], @MessageId id: String): Mono[Any] =
    animal.flatMap(messageProcessor.handleAnimalMessage(_))

  @PushSubscription(value = "animals-legacy-push", contentType = "application/xml") // <4>
  def receiveXML(animal: Mono[Animal], @MessageId id: String): Mono[Any] =
    animal.flatMap(messageProcessor.handleAnimalMessage(_))
// end::clazz[]
