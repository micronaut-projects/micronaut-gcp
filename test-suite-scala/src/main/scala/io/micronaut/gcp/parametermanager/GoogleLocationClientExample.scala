package io.micronaut.gcp.parametermanager

//tag::imports[]
import com.google.cloud.parametermanager.v1.ParameterManagerClient
import com.google.cloud.parametermanager.v1.ParameterVersionName
import io.micronaut.context.event.StartupEvent
import io.micronaut.runtime.event.annotation.EventListener
//end::imports[]

//tag::clazz[]
class GoogleLocationClientExample(client: ParameterManagerClient): // <1>

  @EventListener
  def onStartup(event: StartupEvent): Unit =
    val parameterVersion = client.getParameterVersion(ParameterVersionName.of("my-project", "us-east1", "parameterName", "parameterVersion"))
    val parameter = parameterVersion.getPayload.getData.toStringUtf8
//end::clazz[]
