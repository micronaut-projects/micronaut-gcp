//tag::imports[]
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { provided } from "micronaut";
import type { bytes } from "micronaut";
// end::imports[]

// tag::clazz[]
@PubSubClient // <1>
export abstract class AnimalClient {

    @Topic("animals") // <2>
    send(data: bytes): Promise<void> { // <3>
        return provided();
    }
}
// end::clazz[]
