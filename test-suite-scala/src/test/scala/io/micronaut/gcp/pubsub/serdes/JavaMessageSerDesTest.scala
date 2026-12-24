package io.micronaut.gcp.pubsub.serdes

import io.micronaut.core.serialize.exceptions.SerializationException
import io.micronaut.core.`type`.Argument
import io.micronaut.gcp.pubsub.support.Animal
import org.junit.jupiter.api.Assertions.{assertEquals, assertInstanceOf, assertThrows}
import org.junit.jupiter.api.Test

import java.util.ArrayList

class JavaMessageSerDesTest:

  private val serDes = JavaMessageSerDes()

  @Test
  def readsTheDeclaredType(): Unit =
    val data = serDes.serialize(Animal("cat"))

    val animal = assertInstanceOf(classOf[Animal], serDes.deserialize(data, Argument.of(classOf[Animal])))

    assertEquals("cat", animal.name)

  @Test
  def rejectsAnyOtherType(): Unit =
    assertRejected(ArrayList[String]())
    // filters do not see strings
    assertRejected("cat")

  private def assertRejected(value: Object): Unit =
    val data = serDes.serialize(value)

    assertThrows(classOf[SerializationException], () => serDes.deserialize(data, Argument.of(classOf[Animal])))
