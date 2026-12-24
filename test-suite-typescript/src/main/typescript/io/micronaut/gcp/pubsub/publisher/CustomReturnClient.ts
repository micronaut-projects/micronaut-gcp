// tag::imports[]
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { provided } from "micronaut";
import { Animal } from "../support/Animal";
// end::imports[]

// tag::clazz[]
@PubSubClient
export abstract class CustomReturnClient {

    @Topic("animals")
    send(animal: Animal): Promise<void> { // <1>
        return provided();
    }

    @Topic("animals")
    sendWithId(animal: Animal): Promise<string> { // <2>
        return provided();
    }

    @Topic("animals")
    sendReactive(animal: Animal): AsyncIterable<string> { // <3>
        return provided();
    }
}
// end::clazz[]
