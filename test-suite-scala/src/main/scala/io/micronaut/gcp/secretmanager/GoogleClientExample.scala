package io.micronaut.gcp.secretmanager

//tag::imports[]
import com.google.cloud.secretmanager.v1.AccessSecretVersionRequest
import com.google.cloud.secretmanager.v1.SecretManagerServiceClient
import com.google.cloud.secretmanager.v1.SecretVersionName
import io.micronaut.context.event.StartupEvent
import io.micronaut.runtime.event.annotation.EventListener
//end::imports[]

//tag::clazz[]
class GoogleClientExample(client: SecretManagerServiceClient): // <1>

  @EventListener
  def onStartup(event: StartupEvent): Unit =
    val response = client.accessSecretVersion(AccessSecretVersionRequest.newBuilder()
      .setName(SecretVersionName.of("my-cloud-project", "secretName", "latest").toString)
      .build())
    val secret = response.getPayload.getData.toStringUtf8
//end::clazz[]
