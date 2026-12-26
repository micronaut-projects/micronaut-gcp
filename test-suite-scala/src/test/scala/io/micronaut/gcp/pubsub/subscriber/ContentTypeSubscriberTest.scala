package io.micronaut.gcp.pubsub.subscriber

import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.BeanCreatedEvent
import io.micronaut.context.event.BeanCreatedEventListener
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.http.MediaType
import io.micronaut.pubsub.testcontainers.PubSubEmulator
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.spy
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify

import java.nio.charset.StandardCharsets.UTF_8
import java.util
import scala.compiletime.uninitialized

@MicronautTest
@Property(name = "spec.name", value = "ContentTypeSubscriberTest")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ContentTypeSubscriberTest extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  var publisher: ContentTypeSubscriberTest.TestPublisher = uninitialized

  @Inject
  var subscriber: ContentTypeSubscriber = uninitialized

  @BeforeEach
  def setup(): Unit = Mockito.reset(subscriber)

  @Test
  def testRawBytes(): Unit =
    publisher.publishRaw("foo".getBytes(UTF_8))

    val bytesReceived = ArgumentCaptor.forClass(classOf[Array[Byte]])
    verify(subscriber, timeout(3000)).receiveRaw(bytesReceived.capture(), any())
    assertEquals("foo", String(bytesReceived.getValue, UTF_8))

  @Test
  def testNativeMessage(): Unit =
    publisher.publishNative("foo".getBytes(UTF_8))

    val messageReceived = ArgumentCaptor.forClass(classOf[PubsubMessage])
    verify(subscriber, timeout(3000)).receiveNative(messageReceived.capture())
    assertEquals("foo", messageReceived.getValue.getData.toString(UTF_8))

  @Test
  def testJsonPojo(): Unit =
    publisher.publishAnimal(Animal("dog"))

    val messageReceived = ArgumentCaptor.forClass(classOf[Animal])
    verify(subscriber, timeout(3000)).receivePojo(messageReceived.capture(), any())
    assertEquals("dog", messageReceived.getValue.name)

  @Test
  def testXmlPojo(): Unit =
    publisher.publishAnimalAsXml(Animal("cat"))

    val messageReceived = ArgumentCaptor.forClass(classOf[Animal])
    verify(subscriber, timeout(3000)).receiveXML(messageReceived.capture(), any())
    assertEquals("cat", messageReceived.getValue.name)

object ContentTypeSubscriberTest:

  @Singleton
  @PubSubClient
  @Requires(property = "spec.name", value = "ContentTypeSubscriberTest")
  trait TestPublisher:

    @Topic("raw-subscription")
    def publishRaw(payload: Array[Byte]): Unit

    @Topic("native-subscription")
    def publishNative(payload: Array[Byte]): Unit

    @Topic("animals")
    def publishAnimal(animal: Animal): Unit

    @Topic(value = "animals-legacy", contentType = MediaType.APPLICATION_XML)
    def publishAnimalAsXml(animal: Animal): Unit

  @Singleton
  @Requires(property = "spec.name", value = "ContentTypeSubscriberTest")
  class SubscriberCreatedListener extends BeanCreatedEventListener[ContentTypeSubscriber]:

    override def onCreated(event: BeanCreatedEvent[ContentTypeSubscriber]): ContentTypeSubscriber = spy(event.getBean)
