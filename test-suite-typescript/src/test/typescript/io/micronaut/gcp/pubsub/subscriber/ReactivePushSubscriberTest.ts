import { Property } from "java:io.micronaut.context.annotation";
import { ReceivedMessages } from "java:io.micronaut.gcp.pubsub";
import { HttpStatus } from "java:io.micronaut.http";
import { JsonMapper } from "java:io.micronaut.json";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Named } from "java:jakarta.inject";
import { Assertions, BeforeEach, Test } from "java:org.junit.jupiter.api";
import { XmlMapper } from "java:tools.jackson.dataformat.xml";
import type { bytes } from "micronaut";
import { PushClient } from "../PushClient";
import { Animal } from "../support/Animal";

@MicronautTest
@Property({ name: "spec.name", value: "ReactivePushSubscriberTest" })
@Property({ name: "gcp.projectId", value: "test-project" })
export class ReactivePushSubscriberTest {

    @Inject private readonly client!: PushClient;

    @Inject private readonly jsonMapper!: JsonMapper;

    @Inject @Named("xml") private readonly xmlMapper!: XmlMapper;

    @Inject private readonly received!: ReceivedMessages;

    @BeforeEach
    setup(): void {
        this.received.clear();
    }

    @Test
    async receivesBytes(): Promise<void> {
        await this.assertReceived("raw-push-subscription", new TextEncoder().encode("foo"), "bytes foo");
    }

    @Test
    async receivesMessage(): Promise<void> {
        await this.assertReceived("native-push-subscription", new TextEncoder().encode("foo"), "message foo");
    }

    @Test
    async receivesJson(): Promise<void> {
        await this.assertReceived("animals-push", this.jsonMapper.writeValueAsBytes(new Animal("dog")), "animal dog");
    }

    @Test
    async receivesXml(): Promise<void> {
        await this.assertReceived("animals-legacy-push", this.xmlMapper.writeValueAsBytes(new Animal("horse")), "animal horse");
    }

    private async assertReceived(subscription: string, data: bytes, message: string): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.client.push(subscription, data));
        Assertions.assertEquals(message, [...this.received.all()].join());
    }
}
