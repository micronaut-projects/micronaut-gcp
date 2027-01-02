//tag::imports[]
import { Requires } from "java:io.micronaut.context.annotation";
import { PubSubListener, Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
import { PubSubMessageReceiverException, PubSubMessageReceiverExceptionHandler } from "java:io.micronaut.gcp.pubsub.exception";
import { Animal } from "../support/Animal";
// end::imports[]

@Requires({ property: "spec.name", value: "ErrorHandlingSubscriberTest" })
// tag::clazz[]
@PubSubListener
export class ErrorHandlingSubscriber implements PubSubMessageReceiverExceptionHandler { // <1>

    @Subscription("animals")
    onMessage(animal: Animal): void {
        throw new Error("error");
    }

    handle(exception: PubSubMessageReceiverException): void { // <2>
        const listener = exception.getListener(); // <3>
        const state = exception.getState(); // <4>
        const originalMessage = state.getPubsubMessage();
        const contentType = state.getContentType();
        // some logic
        state.getAckReplyConsumer().ack(); // <5>
    }
}
// end::clazz[]
