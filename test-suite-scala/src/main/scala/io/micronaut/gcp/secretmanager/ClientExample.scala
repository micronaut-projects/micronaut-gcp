package io.micronaut.gcp.secretmanager

//tag::imports[]
import io.micronaut.context.event.StartupEvent
import io.micronaut.gcp.secretmanager.client.SecretManagerClient
import io.micronaut.runtime.event.annotation.EventListener
import reactor.core.publisher.Mono
//end::imports[]

//tag::clazz[]
class ClientExample(client: SecretManagerClient):

  @EventListener
  def onStartup(event: StartupEvent): Unit =
    val secret = Mono.from(client.getSecret("secretId")) // <1>
    val v2 = Mono.from(client.getSecret("secretId", "v2")) // <2>
    val fromOtherProject = Mono.from(client.getSecret("secretId", "latest", "another-project-id")) // <3>
//end::clazz[]
