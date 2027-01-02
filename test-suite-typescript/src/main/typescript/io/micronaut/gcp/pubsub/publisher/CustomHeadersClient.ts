// tag::imports[]
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { MessageHeader } from "java:io.micronaut.messaging.annotation";
import { provided } from "micronaut";
import type { int } from "micronaut";
import { Animal } from "../support/Animal";
// end::imports[]

// tag::clazz[]
@PubSubClient
@MessageHeader({ name: "application-name", value: "petclinic" }) // <1>
export abstract class CustomHeadersClient {

    @MessageHeader({ name: "status", value: "healthy" }) // <2>
    @Topic("animals")
    sendWithStaticHeaders(animal: Animal): Promise<void> {
        return provided();
    }

    @Topic("animals")
    sendWithDynamicHeaders(animal: Animal, @MessageHeader({ name: "code" }) code: int): Promise<void> { // <3>
        return provided();
    }
}
// end::clazz[]
