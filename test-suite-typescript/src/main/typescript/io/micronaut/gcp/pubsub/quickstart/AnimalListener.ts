import { Requires } from "java:io.micronaut.context.annotation";
//tag::imports[]
import { PubSubListener } from "java:io.micronaut.gcp.pubsub.annotation";
import type { bytes } from "micronaut";
// end::imports[]
//tag::pushimport[]
import { PushSubscription } from "java:io.micronaut.gcp.pubsub.annotation";
//end::pushimport[]
//tag::pullimport[]
import { Subscription } from "java:io.micronaut.gcp.pubsub.annotation";
//end::pullimport[]

@Requires({ property: "spec.name", value: "QuickstartTest" })
// tag::clazz[]
@PubSubListener // <1>
export class AnimalListener {
// end::clazz[]
// tag::pull[]
    @Subscription("animals") // <2>
    onMessage(data: bytes): void { // <3>
        console.log("Message received");
    }
// end::pull[]

// tag::push[]
    @PushSubscription("animals-push") // <2>
    onPushMessage(data: bytes): void { // <3>
        console.log("Message received");
    }
// end::push[]
// tag::clazzend[]
}
// end::clazzend[]
