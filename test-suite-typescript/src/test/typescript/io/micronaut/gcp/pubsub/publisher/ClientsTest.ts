import { ByteString } from "java:com.google.protobuf";
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { MockPubSubEngine } from "java:io.micronaut.gcp.pubsub";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, BeforeEach, Test } from "java:org.junit.jupiter.api";
import { MultipleProjectClient } from "../client/MultipleProjectClient";
import { SimpleClient } from "../client/SimpleClient";
import { LocationClient } from "../ordering/LocationClient";
import { OrderService } from "../ordering/OrderService";
import { Animal } from "../support/Animal";
import { CustomConfigurationClient } from "./CustomConfigurationClient";
import { CustomHeadersClient } from "./CustomHeadersClient";
import { CustomReturnClient } from "./CustomReturnClient";
import { CustomSerDesClient } from "./CustomSerDesClient";

const ANIMALS = "projects/gcp-test-suite/topics/animals";
const DOG = '{"name":"dog"}';

@MicronautTest
export class ClientsTest {

    @Inject private readonly engine!: MockPubSubEngine;

    @Inject private readonly simple!: SimpleClient;

    @Inject private readonly multipleProject!: MultipleProjectClient;

    @Inject private readonly location!: LocationClient;

    @Inject private readonly orders!: OrderService;

    @Inject private readonly configuration!: CustomConfigurationClient;

    @Inject private readonly headers!: CustomHeadersClient;

    @Inject private readonly returns!: CustomReturnClient;

    @Inject private readonly serDes!: CustomSerDesClient;

    @BeforeEach
    setup(): void {
        this.engine.clear();
    }

    @Test
    async simpleClient(): Promise<void> {
        await this.simple.sendMessage(this.message("foo"));
        await this.simple.sendBytes(new TextEncoder().encode("bar"));
        await this.simple.sendAnimal(new Animal("dog"));

        this.assertPublished(`${ANIMALS} foo`, `${ANIMALS} bar`, `${ANIMALS} ${DOG}`);
    }

    @Test
    async multipleProjectClient(): Promise<void> {
        await this.multipleProject.sendUS(new Animal("dog"));
        await this.multipleProject.sendEU(new Animal("dog"));

        this.assertPublished(`${ANIMALS} ${DOG}`, `projects/eu-project/topics/animals ${DOG}`);
    }

    @Test
    async locationClient(): Promise<void> {
        await this.location.send(new Animal("dog"));

        Assertions.assertEquals("europe-west1-pubsub.googleapis.com:443", this.published(0).config().getTopicState().getEndpoint());
    }

    @Test
    async orderService(): Promise<void> {
        await this.orders.placeOrder();

        this.assertPublished('projects/gcp-test-suite/topics/orders {"quantity":100,"symbol":"GOOG"}');
        Assertions.assertEquals("GOOG", this.published(0).message().getOrderingKey());
        Assertions.assertTrue(this.published(0).config().getTopicState().getOrdered());
    }

    @Test
    async customConfigurationClient(): Promise<void> {
        await this.configuration.batchSend(new Animal("dog"));
        await this.configuration.send(new Animal("dog"));

        Assertions.assertEquals("batching", this.published(0).config().getTopicState().getConfigurationName());
        Assertions.assertEquals("immediate", this.published(1).config().getTopicState().getConfigurationName());
    }

    @Test
    async customHeadersClient(): Promise<void> {
        await this.headers.sendWithStaticHeaders(new Animal("dog"));
        await this.headers.sendWithDynamicHeaders(new Animal("dog"), 42);

        Assertions.assertEquals("petclinic", this.header(0, "application-name"));
        Assertions.assertEquals("healthy", this.header(0, "status"));
        Assertions.assertEquals("petclinic", this.header(1, "application-name"));
        Assertions.assertEquals("42", this.header(1, "code"));
    }

    @Test
    async customReturnClient(): Promise<void> {
        await this.returns.send(new Animal("dog"));
        Assertions.assertEquals(MockPubSubEngine.MESSAGE_ID, await this.returns.sendWithId(new Animal("dog")));

        const ids: string[] = [];
        for await (const id of this.returns.sendReactive(new Animal("dog"))) {
            ids.push(id);
        }
        Assertions.assertEquals(MockPubSubEngine.MESSAGE_ID, ids.join());
        Assertions.assertEquals(3, this.engine.published().size());
    }

    @Test
    async customSerDesClient(): Promise<void> {
        await this.serDes.sendMessage(this.message("foo"));
        await this.serDes.sendBytes(new TextEncoder().encode("bar"));
        await this.serDes.sendImage(new TextEncoder().encode("image"));
        await this.serDes.sendAnimal(new Animal("dog"));
        await this.serDes.sendAnimalAsXml(new Animal("dog"));

        this.assertPublished(`${ANIMALS} foo`, `${ANIMALS} bar`, `${ANIMALS} image`, `${ANIMALS} ${DOG}`, `${ANIMALS} <Animal><name>dog</name></Animal>`);
        Assertions.assertEquals("", this.header(0, "Content-Type"));
        Assertions.assertEquals("application/json", this.header(1, "Content-Type"));
        Assertions.assertEquals("image/gif", this.header(2, "Content-Type"));
        Assertions.assertEquals("application/json", this.header(3, "Content-Type"));
        Assertions.assertEquals("application/xml", this.header(4, "Content-Type"));
    }

    private message(data: string): PubsubMessage {
        return PubsubMessage.newBuilder().setData(ByteString.copyFromUtf8(data)).build();
    }

    private published(index: number): MockPubSubEngine.Published {
        return this.engine.published().get(index);
    }

    private header(index: number, name: string): string {
        return this.published(index).message().getAttributesOrDefault(name, "");
    }

    private assertPublished(...expected: string[]): void {
        const actual = [...this.engine.published()].map(published => `${published.topic()} ${published.message().getData().toStringUtf8()}`);
        Assertions.assertEquals(expected.join("\n"), actual.join("\n"));
    }
}
