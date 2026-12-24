package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.MessageId
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.Subscription
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.http.MediaType
// end::imports[]

@Requires(property = "spec.name", value = "ContentTypeSubscriberTest")
// tag::clazz[]
@PubSubListener
class ContentTypeSubscriber:

  @Subscription("raw-subscription") // <1>
  def receiveRaw(data: Array[Byte], @MessageId id: String): Unit =
    ()

  @Subscription("native-subscription") // <2>
  def receiveNative(message: PubsubMessage): Unit =
    ()

  @Subscription("animals") // <3>
  def receivePojo(animal: Animal, @MessageId id: String): Unit =
    ()

  @Subscription(value = "animals-legacy", contentType = MediaType.APPLICATION_XML) // <4>
  def receiveXML(animal: Animal, @MessageId id: String): Unit =
    ()
// end::clazz[]
