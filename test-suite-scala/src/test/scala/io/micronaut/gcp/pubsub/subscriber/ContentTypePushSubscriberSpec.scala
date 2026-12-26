package io.micronaut.gcp.pubsub.subscriber

import com.google.pubsub.v1.PubsubMessage
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.BeanCreatedEvent
import io.micronaut.context.event.BeanCreatedEventListener
import io.micronaut.gcp.pubsub.push.PushRequest
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.json.JsonMapper
import io.micronaut.pubsub.testcontainers.PubSubEmulator
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import jakarta.inject.Named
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
import tools.jackson.dataformat.xml.XmlMapper

import java.nio.charset.StandardCharsets.UTF_8
import java.util
import java.util.Base64
import scala.compiletime.uninitialized

//tag::clazzBegin[]
@MicronautTest
@Property(name = "spec.name", value = "ContentTypePushSubscriberTest")
@Property(name = "gcp.projectId", value = "test-project")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ContentTypePushSubscriberSpec extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  var jsonMapper: JsonMapper = uninitialized

//end::clazzBegin[]
//tag::injectClient[]
  @Inject
  @Client("/")
  var pushClient: HttpClient = uninitialized

//end::injectClient[]
  @Inject
  var subscriber: ContentTypePushSubscriber = uninitialized

  @Inject
  @Named("xml")
  var xmlMapper: XmlMapper = uninitialized

  @BeforeEach
  def setup(): Unit = Mockito.reset(subscriber)

  @Test
  def testRawBytes(): Unit =
    val request = pushRequest("raw-push-subscription", "foo".getBytes(UTF_8))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)
    val bytesReceived = ArgumentCaptor.forClass(classOf[Array[Byte]])
    verify(subscriber, timeout(3000)).receiveRaw(bytesReceived.capture(), any())
    assertEquals("foo", String(bytesReceived.getValue, UTF_8))

  @Test
  def testNativeMessage(): Unit =
    val request = pushRequest("native-push-subscription", "foo".getBytes(UTF_8))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)
    val messageReceived = ArgumentCaptor.forClass(classOf[PubsubMessage])
    verify(subscriber, timeout(3000)).receiveNative(messageReceived.capture())
    assertEquals("foo", messageReceived.getValue.getData.toString(UTF_8))

//tag::testMethodBegin[]
  @Test
  def testJsonPojo(): Unit =
    val dog = Animal("dog")

    val encodedData = Base64.getEncoder.encodeToString(jsonMapper.writeValueAsBytes(dog)) // <1>

    val request = PushRequest(
      "projects/test-project/subscriptions/animals-push", // <2>
      PushRequest.PushMessage(util.HashMap(), encodedData, "1", "2021-02-26T19:13:55.749Z")
    )

    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request)) // <3>

    assertEquals(HttpStatus.OK, response.getStatus)
//end::testMethodBegin[]
    val messageReceived = ArgumentCaptor.forClass(classOf[Animal])
    verify(subscriber, timeout(3000)).receivePojo(messageReceived.capture(), any())
    assertEquals("dog", messageReceived.getValue.name)
//tag::testMethodEnd[]
//end::testMethodEnd[]

  @Test
  def testXmlPojo(): Unit =
    val request = pushRequest("animals-legacy-push", xmlMapper.writeValueAsBytes(Animal("cat")))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)
    val messageReceived = ArgumentCaptor.forClass(classOf[Animal])
    verify(subscriber, timeout(3000)).receiveXML(messageReceived.capture(), any())
    assertEquals("cat", messageReceived.getValue.name)

  private def pushRequest(subscription: String, data: Array[Byte]): PushRequest =
    val encodedData = Base64.getEncoder.encodeToString(data)
    PushRequest(
      s"projects/test-project/subscriptions/$subscription",
      PushRequest.PushMessage(util.HashMap(), encodedData, "1", "2021-02-26T19:13:55.749Z")
    )

//tag::clazzEnd[]
//end::clazzEnd[]

object ContentTypePushSubscriberSpec:

  @Singleton
  @Requires(property = "spec.name", value = "ContentTypePushSubscriberTest")
  class SubscriberCreatedListener extends BeanCreatedEventListener[ContentTypePushSubscriber]:

    override def onCreated(event: BeanCreatedEvent[ContentTypePushSubscriber]): ContentTypePushSubscriber = spy(event.getBean)
