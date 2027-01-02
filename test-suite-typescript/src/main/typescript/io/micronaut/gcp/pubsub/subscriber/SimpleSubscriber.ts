//tag::imports[]
import { Requires } from "java:io.micronaut.context.annotation";
import { PubSubListener, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { Animal } from "../support/Animal";
// end::imports[]

@Requires({ property: "spec.name", value: "SimpleSubscriberTest" })
// tag::clazz[]
@PubSubListener // <1>
export class SimpleSubscriber {

    @Subscription("animals") // <2>
    onMessage(animal: Animal): void {
    }

    @Subscription("projects/eu-project/subscriptions/animals") // <3>
    onMessageEU(animal: Animal): void {
    }
}
// end::clazz[]
