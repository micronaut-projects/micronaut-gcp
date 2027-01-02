// tag::imports[]
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { provided } from "micronaut";
import { Animal } from "../support/Animal";
// end::imports[]

// tag::clazz[]
@PubSubClient
export abstract class CustomConfigurationClient {

    @Topic({ value: "animals", configuration: "batching" }) // <1>
    batchSend(animal: Animal): Promise<void> {
        return provided();
    }

    @Topic({ value: "animals", configuration: "immediate" }) // <2>
    send(animal: Animal): Promise<void> {
        return provided();
    }
}
// end::clazz[]
