import { Property } from "java:io.micronaut.context.annotation";
import { MockPubSubEngine } from "java:io.micronaut.gcp.pubsub";
import { HttpStatus } from "java:io.micronaut.http";
import { JsonMapper } from "java:io.micronaut.json";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { PushClient } from "../PushClient";
import { Animal } from "../support/Animal";
import { TestPublisher } from "../TestPublisher";

// A generator that fails after an await refuses the message, as the guide says
@MicronautTest
@Property({ name: "spec.name", value: "FailingSubscriberTest" })
@Property({ name: "gcp.projectId", value: "test-project" })
export class FailingSubscriberTest {

    @Inject private readonly publisher!: TestPublisher;

    @Inject private readonly engine!: MockPubSubEngine;

    @Inject private readonly client!: PushClient;

    @Inject private readonly jsonMapper!: JsonMapper;

    @Test
    async pull(): Promise<void> {
        await this.publisher.sendAnimal(new Animal("dog"));
        Assertions.assertEquals(MockPubSubEngine.NACK, await this.engine.reply("animals"));
    }

    @Test
    async push(): Promise<void> {
        const status = await this.client.push("animals-push", this.jsonMapper.writeValueAsBytes(new Animal("dog")));
        Assertions.assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, status);
    }
}
