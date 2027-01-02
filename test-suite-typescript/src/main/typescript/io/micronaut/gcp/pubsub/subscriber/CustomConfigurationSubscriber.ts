//tag::imports[]
import { Requires } from "java:io.micronaut.context.annotation";
import { PubSubListener, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { Animal } from "../support/Animal";
//end::imports[]

@Requires({ property: "spec.name", value: "CustomConfigurationSubscriberTest" })
//tag::clazz[]
@PubSubListener
export class CustomConfigurationSubscriber {

    @Subscription({ value: "animals", configuration: "custom" }) // <1>
    onMessage(animal: Animal): void {
    }
}
//end::clazz[]
