//tag::imports[]
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { provided } from "micronaut";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
// end::imports[]

// tag::clazz[]
@PubSubClient // <1>
export abstract class SimpleClient {

    @Topic("animals")
    sendMessage(message: PubsubMessage): Promise<void> { // <2>
        return provided();
    }

    @Topic("animals")
    sendBytes(data: bytes): Promise<void> { // <3>
        return provided();
    }

    @Topic("animals")
    sendAnimal(animal: Animal): Promise<void> { // <4>
        return provided();
    }
}
// end::clazz[]
