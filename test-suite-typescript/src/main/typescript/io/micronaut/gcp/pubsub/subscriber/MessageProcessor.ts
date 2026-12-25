import { PubsubMessage } from "java:com.google.pubsub.v1";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";

export abstract class MessageProcessor {

    abstract processBytes(message: bytes): boolean;

    abstract processMessage(message: PubsubMessage): boolean;

    abstract processAnimal(message: Animal): boolean;

    abstract handleByteArrayMessage(message: bytes): Promise<boolean>;

    abstract handlePubSubMessage(message: PubsubMessage): Promise<boolean>;

    abstract handleAnimalMessage(message: Animal): Promise<boolean>;
}
