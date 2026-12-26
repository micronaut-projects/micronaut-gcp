package io.micronaut.gcp.pubsub.subscriber

import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.http.MediaType
import io.micronaut.pubsub.testcontainers.PubSubEmulator
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import reactor.core.publisher.Mono

import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration
import java.util
import scala.compiletime.uninitialized

@MicronautTest
@Property(name = "spec.name", value = "ReactiveSubscriberTest")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReactiveSubscriberTest extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  var publisher: ReactiveSubscriberTest.TestPublisher = uninitialized

  @volatile
  private var unwrappedResult: Object = uninitialized

  @BeforeEach
  def setup(): Unit = unwrappedResult = null

  @Test
  def testRawBytes(): Unit =
    publisher.publishRaw("foo".getBytes(UTF_8))

    awaitResult()
    assertEquals("foo", String(assertInstanceOf(classOf[Array[Byte]], unwrappedResult), UTF_8))

  @Test
  def testNativeMessage(): Unit =
    publisher.publishNative("foo".getBytes(UTF_8))

    awaitResult()
    assertEquals("foo", assertInstanceOf(classOf[PubsubMessage], unwrappedResult).getData.toString(UTF_8))

  @Test
  def testJsonPojo(): Unit =
    publisher.publishAnimal(Animal("dog"))

    awaitResult()
    assertEquals("dog", assertInstanceOf(classOf[Animal], unwrappedResult).name)

  @Test
  def testXmlPojo(): Unit =
    publisher.publishAnimalAsXml(Animal("cat"))

    awaitResult()
    assertEquals("cat", assertInstanceOf(classOf[Animal], unwrappedResult).name)

  private def awaitResult(): Unit =
    await().atMost(Duration.ofSeconds(2)).untilAsserted(() => assertNotNull(unwrappedResult))

  @MockBean(classOf[MessageProcessor])
  def mockMessageProcessor(): MessageProcessor = new MessageProcessor:

    override def handleByteArrayMessage(message: Array[Byte]): Mono[Boolean] =
      unwrappedResult = message
      super.handleByteArrayMessage(message)

    override def handlePubSubMessage(pubsubMessage: PubsubMessage): Mono[Boolean] =
      unwrappedResult = pubsubMessage
      super.handlePubSubMessage(pubsubMessage)

    override def handleAnimalMessage(message: Animal): Mono[Boolean] =
      unwrappedResult = message
      super.handleAnimalMessage(message)

object ReactiveSubscriberTest:

  @Singleton
  @PubSubClient
  @Requires(property = "spec.name", value = "ReactiveSubscriberTest")
  trait TestPublisher:

    @Topic("raw-subscription")
    def publishRaw(payload: Array[Byte]): Unit

    @Topic("native-subscription")
    def publishNative(payload: Array[Byte]): Unit

    @Topic("animals")
    def publishAnimal(animal: Animal): Unit

    @Topic(value = "animals-legacy", contentType = MediaType.APPLICATION_XML)
    def publishAnimalAsXml(animal: Animal): Unit
