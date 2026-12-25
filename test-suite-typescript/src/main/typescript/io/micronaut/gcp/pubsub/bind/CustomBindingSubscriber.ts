//tag::imports[]
import { PubSubListener, PushSubscription } from "java:io.micronaut.gcp.pubsub.annotation";
import type { long } from "micronaut";
import { Animal } from "../support/Animal";
import { MessagePublishTime } from "./MessagePublishTime";
//end::imports[]

// tag::clazz[]
@PubSubListener
export class CustomBindingSubscriber {

    @PushSubscription("animals-push-time")
    onMessage(animal: Animal, @MessagePublishTime publishTime: long): void { // <1>
    }
}
// end::clazz[]
