import { Property } from "java:io.micronaut.context.annotation";
import { MockPubSubEngine, ReceivedMessages } from "java:io.micronaut.gcp.pubsub";
import { HttpStatus } from "java:io.micronaut.http";
import { JsonMapper } from "java:io.micronaut.json";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, BeforeEach, Test } from "java:org.junit.jupiter.api";
import { PushClient } from "../PushClient";
import { Animal } from "../support/Animal";
import { TestPublisher } from "../TestPublisher";

// A message is answered only after the generator has ended, and a failure reaches the exception handler of the listener
@MicronautTest
@Property({ name: "spec.name", value: "SlowSubscriberTest" })
@Property({ name: "gcp.projectId", value: "test-project" })
export class SlowSubscriberTest {

    @Inject private readonly publisher!: TestPublisher;

    @Inject private readonly engine!: MockPubSubEngine;

    @Inject private readonly client!: PushClient;

    @Inject private readonly jsonMapper!: JsonMapper;

    @Inject private readonly received!: ReceivedMessages;

    @BeforeEach
    setup(): void {
        this.engine.clear();
        this.received.clear();
    }

    @Test
    async pull(): Promise<void> {
        await this.publisher.sendAnimal(new Animal("dog"));
        Assertions.assertEquals(MockPubSubEngine.ACK, await this.engine.reply("animals"));
        this.assertReceived("finished dog");
    }

    @Test
    async push(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.client.push("animals-push", this.jsonMapper.writeValueAsBytes(new Animal("dog"))));
        this.assertReceived("finished dog");
    }

    @Test
    async pullFails(): Promise<void> {
        await this.publisher.sendAnimal(new Animal("cat"));
        Assertions.assertEquals(MockPubSubEngine.NACK, await this.engine.reply("animals"));
        this.assertReceived('handled {"name":"cat"}');
    }

    @Test
    async pushFails(): Promise<void> {
        Assertions.assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, await this.client.push("animals-push", this.jsonMapper.writeValueAsBytes(new Animal("cat"))));
        this.assertReceived('handled {"name":"cat"}');
    }

    private assertReceived(message: string): void {
        Assertions.assertEquals(message, [...this.received.all()].join());
    }
}
