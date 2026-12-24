package io.micronaut.gcp.pubsub.subscriber

import io.micronaut.aop.InterceptedProxy
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.BeanCreatedEvent
import io.micronaut.context.event.BeanCreatedEventListener
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.bind.DefaultPubSubAcknowledgement
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.messaging.Acknowledgement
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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.spy
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.mockito.Mockito.when
import reactor.core.publisher.Mono

import java.time.Duration
import java.util
import scala.compiletime.uninitialized

@MicronautTest
@Property(name = "spec.name", value = "AcknowledgementSubscriberTest")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AcknowledgementSubscriberTest extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  var publisher: AcknowledgementSubscriberTest.TestPublisher = uninitialized

  @Inject
  var messageProcessorProxy: MessageProcessor = uninitialized

  // Mockito needs the mock behind the proxy of the replaced bean
  private def messageProcessor: MessageProcessor =
    messageProcessorProxy.asInstanceOf[InterceptedProxy[MessageProcessor]].interceptedTarget()

  @Inject
  var subscriber: AcknowledgementSubscriber = uninitialized

  @BeforeEach
  def setup(): Unit = Mockito.reset[Object](messageProcessor, subscriber)

  @Test
  def testBlockingAck(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(true))

    publisher.publishAnimal(Animal("dog"))

    val animalArg = ArgumentCaptor.forClass(classOf[Animal])
    val ackArg = ArgumentCaptor.forClass(classOf[Acknowledgement])

    verify(subscriber, timeout(5000)).onMessage(animalArg.capture(), ackArg.capture())
    assertEquals("dog", animalArg.getValue.name)
    val acknowledgement = assertInstanceOf(classOf[DefaultPubSubAcknowledgement], ackArg.getValue)
    await().atMost(Duration.ofSeconds(3)).untilAsserted(() => assertTrue(acknowledgement.isClientAck))

  @Test
  def testBlockingNack(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(false), Mono.just(true))

    publisher.publishAnimal(Animal("cat"))

    val animalArg = ArgumentCaptor.forClass(classOf[Animal])
    val ackArg = ArgumentCaptor.forClass(classOf[Acknowledgement])

    verify(subscriber, timeout(5000).times(2)).onMessage(animalArg.capture(), ackArg.capture())
    assertEquals("cat", animalArg.getValue.name)
    val acknowledgement = assertInstanceOf(classOf[DefaultPubSubAcknowledgement], ackArg.getValue)
    await().atMost(Duration.ofSeconds(3)).untilAsserted(() => assertTrue(acknowledgement.isClientAck))

  @Test
  def testAsyncAck(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(true))

    publisher.publishAnimalAsync(Animal("dog"))

    val animalArg = ArgumentCaptor.forClass(classOf[Mono[Animal]])
    val ackArg = ArgumentCaptor.forClass(classOf[Acknowledgement])

    verify(subscriber, timeout(5000)).onReactiveMessage(animalArg.capture(), ackArg.capture())
    assertNotNull(animalArg.getValue)
    val acknowledgement = assertInstanceOf(classOf[DefaultPubSubAcknowledgement], ackArg.getValue)
    await().atMost(Duration.ofSeconds(3)).untilAsserted(() => assertTrue(acknowledgement.isClientAck))

  @Test
  def testAsyncNack(): Unit =
    when(messageProcessor.handleAnimalMessage(any())).thenReturn(Mono.just(false), Mono.just(true))

    publisher.publishAnimalAsync(Animal("cat"))

    val animalArg = ArgumentCaptor.forClass(classOf[Mono[Animal]])
    val ackArg = ArgumentCaptor.forClass(classOf[Acknowledgement])

    verify(subscriber, timeout(5000).times(2)).onReactiveMessage(animalArg.capture(), ackArg.capture())
    assertNotNull(animalArg.getValue)
    val acknowledgement = assertInstanceOf(classOf[DefaultPubSubAcknowledgement], ackArg.getValue)
    await().atMost(Duration.ofSeconds(3)).untilAsserted(() => assertTrue(acknowledgement.isClientAck))

  @MockBean(classOf[MessageProcessor])
  def mockMessageProcessor(): MessageProcessor = mock(classOf[MessageProcessor])

object AcknowledgementSubscriberTest:

  @Singleton
  @PubSubClient
  @Requires(property = "spec.name", value = "AcknowledgementSubscriberTest")
  trait TestPublisher:

    @Topic("animals")
    def publishAnimal(animal: Animal): Unit

    @Topic("animals-async")
    def publishAnimalAsync(animal: Animal): Unit

  @Singleton
  @Requires(property = "spec.name", value = "AcknowledgementSubscriberTest")
  class SubscriberCreatedListener extends BeanCreatedEventListener[AcknowledgementSubscriber]:

    override def onCreated(event: BeanCreatedEvent[AcknowledgementSubscriber]): AcknowledgementSubscriber = spy(event.getBean)
