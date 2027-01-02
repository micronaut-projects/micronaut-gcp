package example.cloudevents

import com.google.events.cloud.storage.v1.StorageObjectData
import example.FunctionsFramework
import io.cloudevents.CloudEventContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import scala.compiletime.uninitialized

class ExampleTest:

  @Test
  def receivesTheEventFromTheFunctionsFramework(): Unit =
    val status = FunctionsFramework.send(classOf[RecordingExample], "cloudevent", """{"bucket": "my-bucket", "name": "my-file.txt"}""",
      "ce-specversion" -> "1.0",
      "ce-id" -> "1",
      "ce-source" -> "//storage.googleapis.com/projects/_/buckets/my-bucket",
      "ce-type" -> "google.cloud.storage.object.v1.finalized"
    )

    assertEquals(200, status)
    assertEquals("google.cloud.storage.object.v1.finalized", RecordingExample.context.getType)
    assertEquals("my-bucket", RecordingExample.data.getBucket)
    assertEquals("my-file.txt", RecordingExample.data.getName)

object RecordingExample:

  @volatile
  var context: CloudEventContext = uninitialized

  @volatile
  var data: StorageObjectData = uninitialized

class RecordingExample extends Example:

  override protected def accept(context: CloudEventContext, data: StorageObjectData): Unit =
    super.accept(context, data)
    RecordingExample.context = context
    RecordingExample.data = data
