import { Requires } from "java:io.micronaut.context.annotation";
//tag::imports[]
import { AccessSecretVersionRequest, SecretManagerServiceClient, SecretVersionName } from "java:com.google.cloud.secretmanager.v1";
import { StartupEvent } from "java:io.micronaut.context.event";
import { EventListener } from "java:io.micronaut.runtime.event.annotation";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { Singleton } from "java:jakarta.inject";
//end::imports[]

@Requires({ property: "spec.name", value: "SecretManagerTest" })
//tag::clazz[]
@Singleton
export class GoogleLocationClientExample {

    constructor(private readonly client: SecretManagerServiceClient) { // <1>
    }

    @EventListener
    @ExecuteOn(TaskExecutors.BLOCKING)
    onStartup(event: StartupEvent): void {
        const response = this.client.accessSecretVersion(AccessSecretVersionRequest
            .newBuilder()
            .setName(SecretVersionName.ofProjectLocationSecretSecretVersionName("my-cloud-project", "us-central1", "secretName", "latest").toString())
            .build());
        const secret = response.getPayload().getData().toStringUtf8();
    }
}
//end::clazz[]
