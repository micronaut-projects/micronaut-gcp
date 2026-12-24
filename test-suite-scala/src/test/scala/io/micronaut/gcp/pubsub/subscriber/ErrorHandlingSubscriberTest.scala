package io.micronaut.gcp.pubsub.subscriber

import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.BeanCreatedEvent
import io.micronaut.context.event.BeanCreatedEventListener
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.exception.PubSubMessageReceiverException
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.pubsub.testcontainers.PubSubEmulator
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.spy
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify

import java.util
import scala.compiletime.uninitialized

@MicronautTest
@Property(name = "spec.name", value = "ErrorHandlingSubscriberTest")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ErrorHandlingSubscriberTest extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  var publisher: ErrorHandlingSubscriberTest.TestPublisher = uninitialized

  @Inject
  var subscriber: ErrorHandlingSubscriber = uninitialized

  @Test
  def testListenerHandlesItsOwnError(): Unit =
    publisher.publishAnimal(Animal("dog"))

    val exception = ArgumentCaptor.forClass(classOf[PubSubMessageReceiverException])
    verify(subscriber, timeout(5000)).handle(exception.capture())
    assertSame(subscriber, exception.getValue.getListener)
    assertEquals("error", exception.getValue.getCause.getMessage)

object ErrorHandlingSubscriberTest:

  @Singleton
  @PubSubClient
  @Requires(property = "spec.name", value = "ErrorHandlingSubscriberTest")
  trait TestPublisher:

    @Topic("animals")
    def publishAnimal(animal: Animal): Unit

  @Singleton
  @Requires(property = "spec.name", value = "ErrorHandlingSubscriberTest")
  class SubscriberCreatedListener extends BeanCreatedEventListener[ErrorHandlingSubscriber]:

    override def onCreated(event: BeanCreatedEvent[ErrorHandlingSubscriber]): ErrorHandlingSubscriber = spy(event.getBean)
