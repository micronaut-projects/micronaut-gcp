import { MockParameterManager } from "java:io.micronaut.gcp.parametermanager";
import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";

@MicronautTest({ startApplication: false })
@Property({ name: "spec.name", value: "ParameterManagerTest" })
export class ParameterManagerTest {

    @Inject private readonly requests!: MockParameterManager.Requests;

    // the listeners of the start-up run on threads of their own
    @Test
    async readsAtStartup(): Promise<void> {
        const expected = [
            "projects/my-project/locations/global/parameters/parameterName/versions/parameterVersion",
            "projects/my-project/locations/us-east1/parameters/parameterName/versions/parameterVersion",
            "gcp-test-suite/parameterName/parameterVersion",
            "other-project-id/parameterName/v1",
            "gcp-test-suite/parameterName/parameterVersion/rendered",
            "other-project-id/parameterName/v1/rendered",
        ];
        const end = Date.now() + 10_000;
        while (this.requests.names().size() < expected.length && Date.now() < end) {
            await new Promise<void>(resolve => setTimeout(resolve, 50));
        }
        Assertions.assertEquals(expected.sort().join("\n"), [...this.requests.names()].sort().join("\n"));
    }
}
