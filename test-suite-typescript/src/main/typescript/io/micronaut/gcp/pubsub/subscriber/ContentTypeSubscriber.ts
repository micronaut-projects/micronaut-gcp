//tag::imports[]
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { Requires } from "java:io.micronaut.context.annotation";
import { MessageId, PubSubListener, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { MediaType } from "java:io.micronaut.http";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
import { MessageProcessor } from "./MessageProcessor";
// end::imports[]

@Requires({ property: "spec.name", value: "ContentTypeSubscriberTest" })
// tag::clazz[]
@PubSubListener
export class ContentTypeSubscriber {

    constructor(private readonly messageProcessor: MessageProcessor) {
    }

    @Subscription("raw-subscription") // <1>
    receiveRaw(data: bytes, @MessageId id: string): void {
        this.messageProcessor.processBytes(data);
    }

    @Subscription("native-subscription") // <2>
    receiveNative(message: PubsubMessage): void {
        this.messageProcessor.processMessage(message);
    }

    @Subscription("animals") // <3>
    receivePojo(animal: Animal, @MessageId id: string): void {
        this.messageProcessor.processAnimal(animal);
    }

    @Subscription({ value: "animals-legacy", contentType: MediaType.APPLICATION_XML }) // <4>
    receiveXML(animal: Animal, @MessageId id: string): void {
        this.messageProcessor.processAnimal(animal);
    }
}
// end::clazz[]
