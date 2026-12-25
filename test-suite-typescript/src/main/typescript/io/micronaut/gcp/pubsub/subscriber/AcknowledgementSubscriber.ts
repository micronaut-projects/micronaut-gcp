//tag::imports[]
import { Requires } from "java:io.micronaut.context.annotation";
import { PubSubListener, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { Acknowledgement } from "java:io.micronaut.messaging";
import { Mono } from "java:reactor.core.publisher";
import { Animal } from "../support/Animal";
import { MessageProcessor } from "./MessageProcessor";
// end::imports[]

@Requires({ property: "spec.name", value: "AcknowledgementSubscriberTest" })
// tag::clazz[]
@PubSubListener
export class AcknowledgementSubscriber {

    constructor(private readonly messageProcessor: MessageProcessor) {
    }

    @Subscription("animals")
    onMessage(animal: Animal, acknowledgement: Acknowledgement): void {
        if (this.messageProcessor.processAnimal(animal)) {
            acknowledgement.ack();
        } else {
            acknowledgement.nack();
        }
    }

    @Subscription("animals-async")
    async *onReactiveMessage(animal: Mono<Animal>, acknowledgement: Acknowledgement): AsyncIterable<boolean> {
        const result = await this.messageProcessor.handleAnimalMessage((await animal)!);
        if (result) {
            acknowledgement.ack();
        } else {
            acknowledgement.nack();
        }
        yield result;
    }
}
// end::clazz[]
