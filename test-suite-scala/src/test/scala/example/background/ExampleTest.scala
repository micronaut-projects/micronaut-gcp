package example.background

import example.FunctionsFramework
import io.micronaut.context.annotation.Replaces
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import scala.compiletime.uninitialized

class ExampleTest:

  @Test
  def receivesTheMessageFromTheFunctionsFramework(): Unit =
    val status = FunctionsFramework.send(classOf[Example], "event", """
      {
        "context": {
          "eventId": "1",
          "timestamp": "2021-02-26T19:13:55.749Z",
          "eventType": "google.pubsub.topic.publish",
          "resource": {"service": "pubsub.googleapis.com"}
        },
        "data": {
          "data": "Zm9v",
          "attributes": {"status": "healthy"},
          "messageId": "1"
        }
      }""")

    assertEquals(200, status)
    assertEquals("Zm9v", RecordingLoggingService.message.data)
    assertEquals("healthy", RecordingLoggingService.message.attributes.get("status"))
    assertEquals("1", RecordingLoggingService.message.messageId)

// The function runs in an application context of its own, so the message is kept outside of it
object RecordingLoggingService:

  @volatile
  var message: PubSubMessage = uninitialized

@Singleton
@Replaces(classOf[LoggingService])
class RecordingLoggingService extends LoggingService:

  override def logMessage(message: PubSubMessage): Unit = RecordingLoggingService.message = message
