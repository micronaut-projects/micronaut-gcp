import { Requires } from "java:io.micronaut.context.annotation";
import { ReceivedMessages } from "java:io.micronaut.gcp.pubsub";
import { PubSubListener, PushSubscription, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { PubSubMessageReceiverException, PubSubMessageReceiverExceptionHandler } from "java:io.micronaut.gcp.pubsub.exception";
import { Mono } from "java:reactor.core.publisher";
import { Animal } from "../support/Animal";

// Goes on after its last value, then ends or, for a cat, fails
@Requires({ property: "spec.name", value: "SlowSubscriberTest" })
@PubSubListener
export class SlowSubscriber implements PubSubMessageReceiverExceptionHandler {

    constructor(private readonly received: ReceivedMessages) {
    }

    @Subscription("animals")
    async *onMessage(animal: Mono<Animal>): AsyncIterable<boolean> {
        yield true;
        await this.finish((await animal)!);
    }

    @PushSubscription("animals-push")
    async *onPushMessage(animal: Mono<Animal>): AsyncIterable<boolean> {
        yield true;
        await this.finish((await animal)!);
    }

    handle(exception: PubSubMessageReceiverException): void {
        this.received.add(`handled ${exception.getState().getPubsubMessage().getData().toStringUtf8()}`);
        exception.getState().getAckReplyConsumer().nack();
    }

    private async finish(animal: Animal): Promise<void> {
        await new Promise<void>(resolve => setTimeout(resolve, 200));
        if (animal.name === "cat") {
            throw new Error("refused");
        }
        this.received.add(`finished ${animal.name}`);
    }
}
