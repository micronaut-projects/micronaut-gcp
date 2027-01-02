import { Property } from "java:io.micronaut.context.annotation";
import { ReceivedMessages } from "java:io.micronaut.gcp.pubsub";
import { PushRequest } from "java:io.micronaut.gcp.pubsub.push";
import { HttpRequest, HttpStatus } from "java:io.micronaut.http";
import { HttpClient } from "java:io.micronaut.http.client";
import { Client } from "java:io.micronaut.http.client.annotation";
import { JsonMapper } from "java:io.micronaut.json";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Named } from "java:jakarta.inject";
import { Base64, HashMap } from "java:java.util";
import { Assertions, BeforeEach, Test } from "java:org.junit.jupiter.api";
import { XmlMapper } from "java:tools.jackson.dataformat.xml";
import { PushClient } from "../PushClient";
import { Animal } from "../support/Animal";

//tag::clazzBegin[]
@MicronautTest
@Property({ name: "spec.name", value: "ContentTypePushSubscriberTest" })
@Property({ name: "gcp.projectId", value: "test-project" })
export class ContentTypePushSubscriberSpec {

    @Inject
    private readonly jsonMapper!: JsonMapper;
//end::clazzBegin[]

//tag::injectClient[]
    @Inject
    @Client("/")
    private readonly pushClient!: HttpClient;
//end::injectClient[]

    @Inject
    @Named("xml")
    private readonly xmlMapper!: XmlMapper;

    @Inject
    private readonly helper!: PushClient;

    @Inject
    private readonly received!: ReceivedMessages;

    @BeforeEach
    setup(): void {
        this.received.clear();
    }

    @Test
    async testRawBytes(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.helper.push("raw-push-subscription", new TextEncoder().encode("foo")));
        Assertions.assertEquals("bytes foo", [...this.received.all()].join());
    }

    @Test
    async testNativeMessage(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.helper.push("native-push-subscription", new TextEncoder().encode("foo")));
        Assertions.assertEquals("message foo", [...this.received.all()].join());
    }

//tag::testMethodBegin[]
    @Test
    async testJsonPojo(): Promise<void> {
        const dog = new Animal("dog");

        const encodedData = Base64.getEncoder().encodeToString(this.jsonMapper.writeValueAsBytes(dog)); // <1>

        const request = new PushRequest("projects/test-project/subscriptions/animals-push", // <2>
            new PushRequest.PushMessage(new HashMap<string, string>(), encodedData, "1", "2021-02-26T19:13:55.749Z"));

        const response = await this.pushClient.exchange(HttpRequest.POST("/push", request)); // <3>

        Assertions.assertEquals(HttpStatus.OK, response!.getStatus());
//end::testMethodBegin[]
        Assertions.assertEquals("animal dog", [...this.received.all()].join());
//tag::testMethodEnd[]
    }
//end::testMethodEnd[]

    @Test
    async testXmlPojo(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.helper.push("animals-legacy-push", this.xmlMapper.writeValueAsBytes(new Animal("horse"))));
        Assertions.assertEquals("animal horse", [...this.received.all()].join());
    }

//tag::clazzEnd[]
}
//end::clazzEnd[]
