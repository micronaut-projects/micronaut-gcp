import { Property } from "java:io.micronaut.context.annotation";
import { HttpStatus } from "java:io.micronaut.http";
import { JsonMapper } from "java:io.micronaut.json";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { PushClient } from "../PushClient";
import { Animal } from "../support/Animal";

@MicronautTest
@Property({ name: "gcp.projectId", value: "test-project" })
export class CustomBindingSubscriberTest {

    @Inject private readonly client!: PushClient;

    @Inject private readonly jsonMapper!: JsonMapper;

    // A parameter that can't be bound fails the request
    @Test
    async bindsThePublishTime(): Promise<void> {
        Assertions.assertEquals(HttpStatus.OK, await this.client.push("animals-push-time", this.jsonMapper.writeValueAsBytes(new Animal("dog"))));
    }
}
