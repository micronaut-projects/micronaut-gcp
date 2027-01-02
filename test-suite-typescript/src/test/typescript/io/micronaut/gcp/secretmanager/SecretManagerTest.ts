import { MockSecretManager } from "java:io.micronaut.gcp.secretmanager";
import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";

@MicronautTest({ startApplication: false })
@Property({ name: "spec.name", value: "SecretManagerTest" })
export class SecretManagerTest {

    @Inject private readonly requests!: MockSecretManager.Requests;

    // the listeners of the start-up run on threads of their own
    @Test
    async readsAtStartup(): Promise<void> {
        const expected = [
            "projects/my-cloud-project/secrets/secretName/versions/latest",
            "projects/my-cloud-project/locations/us-central1/secrets/secretName/versions/latest",
            "gcp-test-suite/secretId/latest",
            "gcp-test-suite/secretId/v2",
            "another-project-id/secretId/latest",
        ];
        const end = Date.now() + 10_000;
        while (this.requests.names().size() < expected.length && Date.now() < end) {
            await new Promise<void>(resolve => setTimeout(resolve, 50));
        }
        Assertions.assertEquals(expected.sort().join("\n"), [...this.requests.names()].sort().join("\n"));
    }
}
