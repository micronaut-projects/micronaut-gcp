import { Property } from "java:io.micronaut.context.annotation";
import { HttpStatus } from "java:io.micronaut.http";
import { JsonMapper } from "java:io.micronaut.json";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { PushClient } from "../PushClient";
import { Animal } from "../support/Animal";

@MicronautTest
@Property({ name: "spec.name", value: "AcknowledgementPushSubscriberTest" })
@Property({ name: "gcp.projectId", value: "test-project" })
export class AcknowledgementPushSubscriberTest {

    @Inject private readonly client!: PushClient;

    @Inject private readonly jsonMapper!: JsonMapper;

    @Test
    async acknowledges(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.push("animals-push", "dog"));
    }

    @Test
    async refuses(): Promise<void> {
        Assertions.assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, await this.push("animals-push", "cat"));
    }

    @Test
    async acknowledgesReactively(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.push("animals-async-push", "dog"));
    }

    @Test
    async refusesReactively(): Promise<void> {
        Assertions.assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, await this.push("animals-async-push", "cat"));
    }

    private push(subscription: string, name: string): Promise<HttpStatus> {
        return this.client.push(subscription, this.jsonMapper.writeValueAsBytes(new Animal(name)));
    }
}
