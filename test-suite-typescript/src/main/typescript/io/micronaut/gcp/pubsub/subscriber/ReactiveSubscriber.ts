//tag::imports[]
import { PubsubMessage } from "java:com.google.pubsub.v1";
import { Requires } from "java:io.micronaut.context.annotation";
import { MessageId, PubSubListener, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { Mono } from "java:reactor.core.publisher";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
import { MessageProcessor } from "./MessageProcessor";
// end::imports[]

@Requires({ property: "spec.name", value: "ReactiveSubscriberTest" })
// tag::clazz[]
@PubSubListener
export class ReactiveSubscriber {

    constructor(private readonly messageProcessor: MessageProcessor) {
    }

    @Subscription("raw-subscription") // <1>
    async *receiveRaw(data: Mono<bytes>, @MessageId id: string): AsyncIterable<boolean> {
        yield await this.messageProcessor.handleByteArrayMessage((await data)!);
    }

    @Subscription("native-subscription") // <2>
    async *receiveNative(message: Mono<PubsubMessage>): AsyncIterable<boolean> {
        yield await this.messageProcessor.handlePubSubMessage((await message)!);
    }

    @Subscription("animals") // <3>
    async *receivePojo(animal: Mono<Animal>, @MessageId id: string): AsyncIterable<boolean> {
        yield await this.messageProcessor.handleAnimalMessage((await animal)!);
    }

    @Subscription({ value: "animals-legacy", contentType: "application/xml" }) // <4>
    async *receiveXML(animal: Mono<Animal>, @MessageId id: string): AsyncIterable<boolean> {
        yield await this.messageProcessor.handleAnimalMessage((await animal)!);
    }
}
// end::clazz[]
