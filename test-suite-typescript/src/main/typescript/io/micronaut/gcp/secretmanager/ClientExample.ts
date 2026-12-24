import { Requires } from "java:io.micronaut.context.annotation";
//tag::imports[]
import { StartupEvent } from "java:io.micronaut.context.event";
import { SecretManagerClient } from "java:io.micronaut.gcp.secretmanager.client";
import { EventListener } from "java:io.micronaut.runtime.event.annotation";
import { Singleton } from "java:jakarta.inject";
//end::imports[]

@Requires({ property: "spec.name", value: "SecretManagerTest" })
//tag::clazz[]
@Singleton
export class ClientExample {

    constructor(private readonly client: SecretManagerClient) {
    }

    @EventListener
    async onStartup(event: StartupEvent): Promise<void> {
        const secret = await this.client.getSecret("secretId"); // <1>
        const v2 = await this.client.getSecret("secretId", "v2"); // <2>
        const fromOtherProject = await this.client.getSecret("secretId", "latest", "another-project-id"); // <3>
    }
}
//end::clazz[]
