package io.micronaut.gcp.pubsub.subscriber

//tag::imports[]
import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.MessageId
import io.micronaut.gcp.pubsub.annotation.PubSubListener
import io.micronaut.gcp.pubsub.annotation.PushSubscription
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.http.MediaType
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
// end::imports[]

@Requires(property = "spec.name", value = "ContentTypePushSubscriberTest")
// tag::clazz[]
@PubSubListener
@ExecuteOn(TaskExecutors.BLOCKING) // <1>
class ContentTypePushSubscriber:

  @PushSubscription("raw-push-subscription") // <2>
  def receiveRaw(data: Array[Byte], @MessageId id: String): Unit =
    // process with blocking code
    ()

  @PushSubscription("native-push-subscription") // <3>
  def receiveNative(message: PubsubMessage): Unit =
    // process with blocking code
    ()

  @PushSubscription("animals-push") // <4>
  def receivePojo(animal: Animal, @MessageId id: String): Unit =
    // process with blocking code
    ()

  @PushSubscription(value = "animals-legacy-push", contentType = MediaType.APPLICATION_XML) // <5>
  def receiveXML(animal: Animal, @MessageId id: String): Unit =
    // process with blocking code
    ()
// end::clazz[]
