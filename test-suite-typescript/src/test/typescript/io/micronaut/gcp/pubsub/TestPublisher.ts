import { PubsubMessage } from "java:com.google.pubsub.v1";
import { PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { MediaType } from "java:io.micronaut.http";
import { MessageHeader } from "java:io.micronaut.messaging.annotation";
import { provided } from "micronaut";
import type { bytes, int } from "micronaut";
import { Animal } from "./support/Animal";

@PubSubClient
export abstract class TestPublisher {

    @Topic("raw-subscription")
    sendBytes(data: bytes): Promise<void> {
        return provided();
    }

    @Topic("native-subscription")
    sendMessage(message: PubsubMessage): Promise<void> {
        return provided();
    }

    @Topic("animals")
    sendAnimal(animal: Animal): Promise<void> {
        return provided();
    }

    @Topic("animals")
    sendAnimalWithCode(animal: Animal, @MessageHeader("code") code: int): Promise<void> {
        return provided();
    }

    @Topic("animals-async")
    sendAnimalAsync(animal: Animal): Promise<void> {
        return provided();
    }

    @Topic({ value: "animals-legacy", contentType: MediaType.APPLICATION_XML })
    sendAnimalAsXml(animal: Animal): Promise<void> {
        return provided();
    }
}
