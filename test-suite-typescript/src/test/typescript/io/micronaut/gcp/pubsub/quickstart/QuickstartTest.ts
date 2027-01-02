import { Property } from "java:io.micronaut.context.annotation";
import { MockPubSubEngine } from "java:io.micronaut.gcp.pubsub";
import { HttpStatus } from "java:io.micronaut.http";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { PushClient } from "../PushClient";
import { Animal } from "../support/Animal";
import { AnimalService } from "./AnimalService";

@MicronautTest
@Property({ name: "spec.name", value: "QuickstartTest" })
@Property({ name: "gcp.projectId", value: "test-project" })
export class QuickstartTest {

    @Inject private readonly service!: AnimalService;

    @Inject private readonly engine!: MockPubSubEngine;

    @Inject private readonly client!: PushClient;

    @Test
    async pull(): Promise<void> {
        await this.service.someBusinessMethod(new Animal("dog"));

        Assertions.assertEquals(MockPubSubEngine.ACK, await this.engine.reply("animals"));
        const published = this.engine.published().get(0);
        Assertions.assertEquals("projects/test-project/topics/animals", published.topic());
        Assertions.assertEquals('{"name":"dog"}', published.message().getData().toStringUtf8());
    }

    @Test
    async push(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.client.push("animals-push", new TextEncoder().encode("{}")));
    }
}
