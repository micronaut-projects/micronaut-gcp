package io.micronaut.gcp.parametermanager

//tag::imports[]
import io.micronaut.context.event.StartupEvent
import io.micronaut.gcp.parametermanager.client.ParameterManagerAccessClient
import io.micronaut.runtime.event.annotation.EventListener
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
//end::imports[]

//tag::clazz[]
class ClientExample(client: ParameterManagerAccessClient):

  @EventListener
  def onStartup(event: StartupEvent): Unit =
    val parameter = Mono.from(client.getParameter("parameterName", "parameterVersion")) // <1>
    val otherProjectParameter = Mono.from(client.getParameter("parameterName", "v1", "other-project-id")) // <2>
    val renderedParameter = Mono.from(client.getRenderedParameter("parameterName", "parameterVersion")) // <3>
    val otherProjectRenderedParameter = Mono.from(client.getRenderedParameter("parameterName", "v1", "other-project-id")) // <4>
    // Nothing is fetched until the publishers are subscribed to
    Flux.merge(parameter, otherProjectParameter, renderedParameter, otherProjectRenderedParameter)
      .subscribe(versionedParameter => println(s"Loaded ${versionedParameter.getName}"))
//end::clazz[]
