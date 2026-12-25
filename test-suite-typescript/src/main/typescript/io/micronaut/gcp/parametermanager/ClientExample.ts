import { Requires } from "java:io.micronaut.context.annotation";
//tag::imports[]
import { StartupEvent } from "java:io.micronaut.context.event";
import { ParameterManagerAccessClient } from "java:io.micronaut.gcp.parametermanager.client";
import { EventListener } from "java:io.micronaut.runtime.event.annotation";
import { Singleton } from "java:jakarta.inject";
//end::imports[]

@Requires({ property: "spec.name", value: "ParameterManagerTest" })
//tag::clazz[]
@Singleton
export class ClientExample {

    constructor(private readonly client: ParameterManagerAccessClient) {
    }

    @EventListener
    async onStartup(event: StartupEvent): Promise<void> {
        const parameter = await this.client.getParameter("parameterName", "parameterVersion"); // <1>
        const otherProjectParameter = await this.client.getParameter("parameterName", "v1", "other-project-id"); // <2>
        const renderedParameter = await this.client.getRenderedParameter("parameterName", "parameterVersion"); // <3>
        const otherProjectRenderedParameter = await this.client.getRenderedParameter("parameterName", "v1", "other-project-id"); // <4>

        for (const versionedParameter of [parameter, otherProjectParameter, renderedParameter, otherProjectRenderedParameter]) {
            console.log(`Loaded ${versionedParameter?.getName()}`);
        }
    }
}
//end::clazz[]
