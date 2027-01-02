import { PubsubMessage } from "java:com.google.pubsub.v1";
import { ReceivedMessages } from "java:io.micronaut.gcp.pubsub";
import { Singleton } from "java:jakarta.inject";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
import { MessageProcessor } from "./MessageProcessor";

// Refuses cats
@Singleton
export class RecordingMessageProcessor extends MessageProcessor {

    constructor(private readonly received: ReceivedMessages) {
        super();
    }

    processBytes(message: bytes): boolean {
        this.received.add(`bytes ${new TextDecoder().decode(new Uint8Array(message))}`);
        return true;
    }

    processMessage(message: PubsubMessage): boolean {
        this.received.add(`message ${message.getData().toStringUtf8()}`);
        return true;
    }

    processAnimal(message: Animal): boolean {
        this.received.add(`animal ${message.name}`);
        return message.name !== "cat";
    }

    async handleByteArrayMessage(message: bytes): Promise<boolean> {
        return this.processBytes(message);
    }

    async handlePubSubMessage(message: PubsubMessage): Promise<boolean> {
        return this.processMessage(message);
    }

    async handleAnimalMessage(message: Animal): Promise<boolean> {
        return this.processAnimal(message);
    }
}
