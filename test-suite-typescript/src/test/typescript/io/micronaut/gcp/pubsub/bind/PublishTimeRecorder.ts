import { ReceivedMessages } from "java:io.micronaut.gcp.pubsub";
import { PubSubListener, PushSubscription } from "java:io.micronaut.gcp.pubsub.annotation";
import type { long } from "micronaut";
import { Animal } from "../support/Animal";
import { MessagePublishTime } from "./MessagePublishTime";

// Records what the binder passes to a listener like the one of the guide
@PubSubListener
export class PublishTimeRecorder {

    constructor(private readonly received: ReceivedMessages) {
    }

    @PushSubscription("animals-push-time-recorded")
    onMessage(animal: Animal, @MessagePublishTime publishTime: long): void {
        this.received.add(`${animal.name} ${publishTime}`);
    }
}
