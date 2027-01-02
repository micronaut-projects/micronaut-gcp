package io.micronaut.gcp.pubsub.bind

import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.BeanCreatedEvent
import io.micronaut.context.event.BeanCreatedEventListener
import io.micronaut.gcp.pubsub.annotation.PubSubClient
import io.micronaut.gcp.pubsub.annotation.Topic
import io.micronaut.gcp.pubsub.support.Animal
import io.micronaut.pubsub.testcontainers.PubSubEmulator
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.spy
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify

import java.util
import scala.compiletime.uninitialized

@MicronautTest
@Property(name = "spec.name", value = "CustomBindingSubscriberTest")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CustomBindingSubscriberTest extends TestPropertyProvider:

  override def getProperties: util.Map[String, String] = PubSubEmulator.getProperties

  @Inject
  var publisher: CustomBindingSubscriberTest.TestPublisher = uninitialized

  @Inject
  var subscriber: CustomBindingSubscriber = uninitialized

  @Test
  def testPublishTimeIsBound(): Unit =
    publisher.publishAnimal(Animal("dog"))

    val animal = ArgumentCaptor.forClass(classOf[Animal])
    val publishTime = ArgumentCaptor.forClass(classOf[Long])
    verify(subscriber, timeout(5000)).onMessage(animal.capture(), publishTime.capture())
    assertEquals("dog", animal.getValue.name)
    assertTrue(publishTime.getValue > 0)

object CustomBindingSubscriberTest:

  @Singleton
  @PubSubClient
  @Requires(property = "spec.name", value = "CustomBindingSubscriberTest")
  trait TestPublisher:

    @Topic("animals")
    def publishAnimal(animal: Animal): Unit

  @Singleton
  @Requires(property = "spec.name", value = "CustomBindingSubscriberTest")
  class SubscriberCreatedListener extends BeanCreatedEventListener[CustomBindingSubscriber]:

    override def onCreated(event: BeanCreatedEvent[CustomBindingSubscriber]): CustomBindingSubscriber = spy(event.getBean)
