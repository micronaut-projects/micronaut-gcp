import { Requires } from "java:io.micronaut.context.annotation";
//tag::imports[]
import { ParameterManagerClient, ParameterVersionName } from "java:com.google.cloud.parametermanager.v1";
import { StartupEvent } from "java:io.micronaut.context.event";
import { EventListener } from "java:io.micronaut.runtime.event.annotation";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { Singleton } from "java:jakarta.inject";
//end::imports[]

@Requires({ property: "spec.name", value: "ParameterManagerTest" })
//tag::clazz[]
@Singleton
export class GoogleLocationClientExample {

    constructor(private readonly client: ParameterManagerClient) { // <1>
    }

    @EventListener
    @ExecuteOn(TaskExecutors.BLOCKING)
    onStartup(event: StartupEvent): void {
        const parameterVersion = this.client.getParameterVersion(ParameterVersionName.of("my-project", "us-east1", "parameterName", "parameterVersion"));
        const parameter = parameterVersion.getPayload().getData().toStringUtf8();
    }
}
//end::clazz[]
