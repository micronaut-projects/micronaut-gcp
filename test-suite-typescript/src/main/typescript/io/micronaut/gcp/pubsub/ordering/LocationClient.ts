//tag::imports[]
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { provided } from "micronaut";
import { Animal } from "../support/Animal";
//end::imports[]

//tag::clazz[]
@PubSubClient
export abstract class LocationClient {

    @Topic({ value: "animals", endpoint: "europe-west1-pubsub.googleapis.com:443" }) // <1>
    send(animal: Animal): Promise<void> {
        return provided();
    }
}
//end::clazz[]
