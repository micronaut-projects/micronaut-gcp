//tag::imports[]
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { Requires } from "java:io.micronaut.context.annotation";
import { MessageId, PubSubListener, PushSubscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { MediaType } from "java:io.micronaut.http";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
import { MessageProcessor } from "./MessageProcessor";
// end::imports[]

@Requires({ property: "spec.name", value: "ContentTypePushSubscriberTest" })
// tag::clazz[]
@PubSubListener
@ExecuteOn(TaskExecutors.BLOCKING) // <1>
export class ContentTypePushSubscriber {

    constructor(private readonly messageProcessor: MessageProcessor) {
    }

    @PushSubscription("raw-push-subscription") // <2>
    receiveRaw(data: bytes, @MessageId id: string): void {
        // process with blocking code
        this.messageProcessor.processBytes(data);
    }

    @PushSubscription("native-push-subscription") // <3>
    receiveNative(message: PubsubMessage): void {
        // process with blocking code
        this.messageProcessor.processMessage(message);
    }

    @PushSubscription("animals-push") // <4>
    receivePojo(animal: Animal, @MessageId id: string): void {
        // process with blocking code
        this.messageProcessor.processAnimal(animal);
    }

    @PushSubscription({ value: "animals-legacy-push", contentType: MediaType.APPLICATION_XML }) // <5>
    receiveXML(animal: Animal, @MessageId id: string): void {
        // process with blocking code
        this.messageProcessor.processAnimal(animal);
    }
}
// end::clazz[]
