//tag::imports[]
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { MediaType } from "java:io.micronaut.http";
import { provided } from "micronaut";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
// end::imports[]

// tag::clazz[]
@PubSubClient
export abstract class CustomSerDesClient {

    @Topic("animals") // <1>
    sendMessage(pubsubMessage: PubsubMessage): Promise<void> {
        return provided();
    }

    @Topic("animals") // <2>
    sendBytes(data: bytes): Promise<void> {
        return provided();
    }

    @Topic({ value: "animals", contentType: MediaType.IMAGE_GIF }) // <3>
    sendImage(data: bytes): Promise<void> {
        return provided();
    }

    @Topic("animals") // <4>
    sendAnimal(animal: Animal): Promise<void> {
        return provided();
    }

    @Topic({ value: "animals", contentType: MediaType.APPLICATION_XML }) // <5>
    sendAnimalAsXml(animal: Animal): Promise<void> {
        return provided();
    }
}
// end::clazz[]
