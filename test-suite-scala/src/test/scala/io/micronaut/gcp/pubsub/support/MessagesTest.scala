package io.micronaut.gcp.pubsub.support

import io.micronaut.context.ApplicationContext
import io.micronaut.json.JsonMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import scala.util.Using

class MessagesTest:

  @Test
  def messagesAreWrittenAsJson(): Unit =
    Using.resource(ApplicationContext.run()): context =>
      val jsonMapper = context.getBean(classOf[JsonMapper])

      assertEquals("""{"quantity":100,"symbol":"GOOG"}""", jsonMapper.writeValueAsString(Order(100, "GOOG")))
      assertEquals("""{"name":"dog"}""", jsonMapper.writeValueAsString(Animal("dog")))
