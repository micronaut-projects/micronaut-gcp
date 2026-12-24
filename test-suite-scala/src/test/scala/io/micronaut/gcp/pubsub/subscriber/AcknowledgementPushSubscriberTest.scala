package io.micronaut.gcp.pubsub.subscriber

import io.micronaut.aop.InterceptedProxy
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
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.json.JsonMapper
import io.micronaut.pubsub.testcontainers.PubSubEmulator
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.spy
import org.mockito.Mockito.when
import reactor.core.publisher.Mono

import java.util
import java.util.Base64
import scala.compiletime.uninitialized

@MicronautTest
@Property(name = "spec.name", value = "AcknowledgementPushSubscriberTest")
@Property(name = "gcp.projectId", value = "test-project")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AcknowledgementPushSubscriberTest extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  @Client("/")
  var pushClient: HttpClient = uninitialized

  @Inject
  var messageProcessorProxy: MessageProcessor = uninitialized

  // Mockito needs the mock behind the proxy of the replaced bean
  private def messageProcessor: MessageProcessor =
    messageProcessorProxy.asInstanceOf[InterceptedProxy[MessageProcessor]].interceptedTarget()

  @Inject
  var subscriber: AcknowledgementPushSubscriber = uninitialized

  @Inject
  var jsonMapper: JsonMapper = uninitialized

  @BeforeEach
  def setup(): Unit = Mockito.reset[Object](messageProcessor, subscriber)

  @Test
  def testBlockingAck(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(true))

    val request = pushRequest("animals-push", jsonMapper.writeValueAsBytes(Animal("dog")))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)

  @Test
  def testBlockingNack(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(false))

    val request = pushRequest("animals-push", jsonMapper.writeValueAsBytes(Animal("cat")))
    val e = assertThrows(
      classOf[HttpClientResponseException],
      () => pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))
    )

    assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, e.getResponse.getStatus)

  @Test
  def testAsyncAck(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(true))

    val request = pushRequest("animals-async-push", jsonMapper.writeValueAsBytes(Animal("dog")))
    val response = pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))

    assertEquals(HttpStatus.OK, response.getStatus)

  @Test
  def testAsyncNack(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(false))

    val request = pushRequest("animals-async-push", jsonMapper.writeValueAsBytes(Animal("cat")))
    val e = assertThrows(
      classOf[HttpClientResponseException],
      () => pushClient.toBlocking.exchange(HttpRequest.POST("/push", request))
    )

    assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, e.getResponse.getStatus)

  private def pushRequest(subscription: String, data: Array[Byte]): PushRequest =
    val encodedData = Base64.getEncoder.encodeToString(data)
    PushRequest(
      s"projects/test-project/subscriptions/$subscription",
      PushRequest.PushMessage(util.HashMap(), encodedData, "1", "2021-02-26T19:13:55.749Z")
    )

  @MockBean(classOf[MessageProcessor])
  def mockMessageProcessor(): MessageProcessor = mock(classOf[MessageProcessor])

object AcknowledgementPushSubscriberTest:

  @Singleton
  @Requires(property = "spec.name", value = "AcknowledgementPushSubscriberTest")
  class SubscriberCreatedListener extends BeanCreatedEventListener[AcknowledgementPushSubscriber]:

    override def onCreated(event: BeanCreatedEvent[AcknowledgementPushSubscriber]): AcknowledgementPushSubscriber = spy(event.getBean)
