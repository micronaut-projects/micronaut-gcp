//tag::imports[]
import { Requires } from "java:io.micronaut.context.annotation";
import { PubSubListener, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { MessageHeader } from "java:io.micronaut.messaging.annotation";
import type { int } from "micronaut";
import { Animal } from "../support/Animal";
// end::imports[]

@Requires({ property: "spec.name", value: "CustomHeaderSubscriberTest" })
// tag::clazz[]
@PubSubListener
export class CustomHeaderSubscriber {

    @Subscription("animals")
    onMessage(animal: Animal, @MessageHeader("Content-Type") contentType: string, @MessageHeader("code") code: int): void { // <1>
    }
}
// end::clazz[]
