import { Property } from "java:io.micronaut.context.annotation";
import { MockPubSubEngine } from "java:io.micronaut.gcp.pubsub";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, BeforeEach, Test } from "java:org.junit.jupiter.api";
import { Animal } from "../support/Animal";
import { TestPublisher } from "../TestPublisher";

@MicronautTest
@Property({ name: "spec.name", value: "AcknowledgementSubscriberTest" })
export class AcknowledgementSubscriberTest {

    @Inject private readonly publisher!: TestPublisher;

    @Inject private readonly engine!: MockPubSubEngine;

    @BeforeEach
    setup(): void {
        this.engine.clear();
    }

    @Test
    async acknowledges(): Promise<void> {
        await this.publisher.sendAnimal(new Animal("dog"));
        Assertions.assertEquals(MockPubSubEngine.ACK, await this.engine.reply("animals"));
    }

    @Test
    async refuses(): Promise<void> {
        await this.publisher.sendAnimal(new Animal("cat"));
        Assertions.assertEquals(MockPubSubEngine.NACK, await this.engine.reply("animals"));
    }

    @Test
    async acknowledgesReactively(): Promise<void> {
        await this.publisher.sendAnimalAsync(new Animal("dog"));
        Assertions.assertEquals(MockPubSubEngine.ACK, await this.engine.reply("animals-async"));
    }

    @Test
    async refusesReactively(): Promise<void> {
        await this.publisher.sendAnimalAsync(new Animal("cat"));
        Assertions.assertEquals(MockPubSubEngine.NACK, await this.engine.reply("animals-async"));
    }
}
