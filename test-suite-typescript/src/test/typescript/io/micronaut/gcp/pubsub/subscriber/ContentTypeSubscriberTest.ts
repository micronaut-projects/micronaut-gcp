import { ByteString } from "java:com.google.protobuf";
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { Property } from "java:io.micronaut.context.annotation";
import { MockPubSubEngine, ReceivedMessages } from "java:io.micronaut.gcp.pubsub";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, BeforeEach, Test } from "java:org.junit.jupiter.api";
import { Animal } from "../support/Animal";
import { TestPublisher } from "../TestPublisher";

@MicronautTest
@Property({ name: "spec.name", value: "ContentTypeSubscriberTest" })
export class ContentTypeSubscriberTest {

    @Inject private readonly publisher!: TestPublisher;

    @Inject private readonly engine!: MockPubSubEngine;

    @Inject private readonly received!: ReceivedMessages;

    @BeforeEach
    setup(): void {
        this.engine.clear();
        this.received.clear();
    }

    @Test
    async receivesBytes(): Promise<void> {
        await this.publisher.sendBytes(new TextEncoder().encode("foo"));
        await this.assertReceived("raw-subscription", "bytes foo");
    }

    @Test
    async receivesMessage(): Promise<void> {
        await this.publisher.sendMessage(PubsubMessage.newBuilder().setData(ByteString.copyFromUtf8("foo")).build());
        await this.assertReceived("native-subscription", "message foo");
    }

    @Test
    async receivesJson(): Promise<void> {
        await this.publisher.sendAnimal(new Animal("dog"));
        await this.assertReceived("animals", "animal dog");
    }

    @Test
    async receivesXml(): Promise<void> {
        await this.publisher.sendAnimalAsXml(new Animal("horse"));
        await this.assertReceived("animals-legacy", "animal horse");
    }

    private async assertReceived(subscription: string, message: string): Promise<void> {
        Assertions.assertEquals(MockPubSubEngine.ACK, await this.engine.reply(subscription));
        Assertions.assertEquals(message, [...this.received.all()].join());
    }
}
