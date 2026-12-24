package io.micronaut.gcp.pubsub.support

import io.micronaut.context.ApplicationContext
import io.micronaut.core.`type`.Argument
import io.micronaut.json.JsonMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import java.util
import scala.util.Using

class MessagesTest:

  @Test
  def messagesAreWrittenAsJson(): Unit =
    Using.resource(ApplicationContext.run()): context =>
      val jsonMapper = context.getBean(classOf[JsonMapper])

      def properties(message: Any) =
        jsonMapper.readValue(jsonMapper.writeValueAsString(message), Argument.mapOf(classOf[String], classOf[Object]))

      assertEquals(util.Map.of("quantity", 100, "symbol", "GOOG"), properties(Order(100, "GOOG")))
      assertEquals(util.Map.of("name", "dog"), properties(Animal("dog")))
