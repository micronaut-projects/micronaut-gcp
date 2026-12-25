import { Requires } from "java:io.micronaut.context.annotation";
import { PubSubListener, PushSubscription, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { Mono } from "java:reactor.core.publisher";
import { Animal } from "../support/Animal";

@Requires({ property: "spec.name", value: "FailingSubscriberTest" })
@PubSubListener
export class FailingSubscriber {

    @Subscription("animals")
    async *onMessage(animal: Mono<Animal>): AsyncIterable<boolean> {
        yield await this.fail((await animal)!);
    }

    @PushSubscription("animals-push")
    async *onPushMessage(animal: Mono<Animal>): AsyncIterable<boolean> {
        yield await this.fail((await animal)!);
    }

    private async fail(animal: Animal): Promise<boolean> {
        await new Promise<void>(resolve => setTimeout(resolve, 50));
        throw new Error(`refused ${animal.name}`);
    }
}
