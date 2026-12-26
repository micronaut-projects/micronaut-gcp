package io.micronaut.gcp.pubsub.subscriber

import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Property
import io.micronaut.gcp.pubsub.push.PushRequest
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.json.JsonMapper
import io.micronaut.pubsub.testcontainers.PubSubEmulator
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import jakarta.inject.Named
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import reactor.core.publisher.Mono
import tools.jackson.dataformat.xml.XmlMapper

import java.nio.charset.StandardCharsets.UTF_8
import java.util
import java.util.Base64
import scala.compiletime.uninitialized

@MicronautTest
@Property(name = "spec.name", value = "ReactivePushSubscriberTest")
@Property(name = "gcp.projectId", value = "test-project")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReactivePushSubscriberTest extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  @Client("/")
  var pushClient: HttpClient = uninitialized

  @Inject
  @Named("xml")
  var xmlMapper: XmlMapper = uninitialized

  @Inject
  var jsonMapper: JsonMapper = uninitialized

  @volatile
  private var unwrappedResult: Object = uninitialized

  @BeforeEach
  def setup(): Unit = unwrappedResult = null

  @Test
  def testRawBytes(): Unit =
    val request = pushRequest("raw-push-subscription", "foo".getBytes(UTF_8))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)
    assertEquals("foo", String(assertInstanceOf(classOf[Array[Byte]], unwrappedResult), UTF_8))

  @Test
  def testNativeMessage(): Unit =
    val request = pushRequest("native-push-subscription", "foo".getBytes(UTF_8))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)
    assertEquals("foo", assertInstanceOf(classOf[PubsubMessage], unwrappedResult).getData.toString(UTF_8))

  @Test
  def testJsonPojo(): Unit =
    val request = pushRequest("animals-push", jsonMapper.writeValueAsBytes(Animal("dog")))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)
    assertEquals("dog", assertInstanceOf(classOf[Animal], unwrappedResult).name)

  @Test
  def testXmlPojo(): Unit =
    val request = pushRequest("animals-legacy-push", xmlMapper.writeValueAsBytes(Animal("cat")))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)
    assertEquals("cat", assertInstanceOf(classOf[Animal], unwrappedResult).name)

  private def pushRequest(subscription: String, data: Array[Byte]): PushRequest =
    val encodedData = Base64.getEncoder.encodeToString(data)
    PushRequest(
      s"projects/test-project/subscriptions/$subscription",
      PushRequest.PushMessage(util.HashMap(), encodedData, "1", "2021-02-26T19:13:55.749Z")
    )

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
