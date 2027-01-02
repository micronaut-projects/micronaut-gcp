package example.cloudevents

import com.google.events.cloud.storage.v1.StorageObjectData
import io.cloudevents.CloudEventContext
import io.micronaut.gcp.function.cloudevents.GoogleCloudEventsFunction
import org.jspecify.annotations.Nullable

class Example extends GoogleCloudEventsFunction[StorageObjectData]: // <1>

  override protected def accept(context: CloudEventContext, @Nullable data: StorageObjectData): Unit = // <2>
    // process the storage object data
    ()
