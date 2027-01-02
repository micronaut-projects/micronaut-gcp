//tag::imports[]
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { provided } from "micronaut";
import { Animal } from "../support/Animal";
// end::imports[]

// tag::clazz[]
@PubSubClient
export abstract class MultipleProjectClient {

    @Topic("animals")
    sendUS(animal: Animal): Promise<void> { // <1>
        return provided();
    }

    @Topic("projects/eu-project/topics/animals")
    sendEU(animal: Animal): Promise<void> { // <2>
        return provided();
    }
}
// end::clazz[]
