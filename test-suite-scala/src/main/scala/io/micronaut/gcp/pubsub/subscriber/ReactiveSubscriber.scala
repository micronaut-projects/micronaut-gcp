package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.MessageId
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.Subscription
import io.micronaut.gcp.pubsub.support.Animal
import reactor.core.publisher.Mono
// end::imports[]

@Requires(property = "spec.name", value = "ReactiveSubscriberTest")
// tag::clazz[]
@PubSubListener
class ReactiveSubscriber(messageProcessor: MessageProcessor):

  @Subscription("raw-subscription") // <1>
  def receiveRaw(data: Mono[Array[Byte]], @MessageId id: String): Mono[Any] =
    data.flatMap(messageProcessor.handleByteArrayMessage(_))

  @Subscription("native-subscription") // <2>
  def receiveNative(message: Mono[PubsubMessage]): Mono[Any] =
    message.flatMap(messageProcessor.handlePubSubMessage(_))

  @Subscription("animals") // <3>
  def receivePojo(animal: Mono[Animal], @MessageId id: String): Mono[Any] =
    animal.flatMap(messageProcessor.handleAnimalMessage(_))

  @Subscription(value = "animals-legacy", contentType = "application/xml") // <4>
  def receiveXML(animal: Mono[Animal], @MessageId id: String): Mono[Any] =
    animal.flatMap(messageProcessor.handleAnimalMessage(_))
// end::clazz[]
