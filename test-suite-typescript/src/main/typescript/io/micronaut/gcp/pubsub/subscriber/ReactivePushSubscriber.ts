//tag::imports[]
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { Requires } from "java:io.micronaut.context.annotation";
import { MessageId, PubSubListener, PushSubscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { Mono } from "java:reactor.core.publisher";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
import { MessageProcessor } from "./MessageProcessor";
// end::imports[]

@Requires({ property: "spec.name", value: "ReactivePushSubscriberTest" })
// tag::clazz[]
@PubSubListener
export class ReactivePushSubscriber {

    constructor(private readonly messageProcessor: MessageProcessor) {
    }

    @PushSubscription("raw-push-subscription") // <1>
    async *receiveRaw(data: Mono<bytes>, @MessageId id: string): AsyncIterable<boolean> {
        yield await this.messageProcessor.handleByteArrayMessage((await data)!);
    }

    @PushSubscription("native-push-subscription") // <2>
    async *receiveNative(message: Mono<PubsubMessage>): AsyncIterable<boolean> {
        yield await this.messageProcessor.handlePubSubMessage((await message)!);
    }

    @PushSubscription("animals-push") // <3>
    async *receivePojo(animal: Mono<Animal>, @MessageId id: string): AsyncIterable<boolean> {
        yield await this.messageProcessor.handleAnimalMessage((await animal)!);
    }

    @PushSubscription({ value: "animals-legacy-push", contentType: "application/xml" }) // <4>
    async *receiveXML(animal: Mono<Animal>, @MessageId id: string): AsyncIterable<boolean> {
        yield await this.messageProcessor.handleAnimalMessage((await animal)!);
    }
}
// end::clazz[]
