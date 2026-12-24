//tag::imports[]
import { OrderingKey, PubSubClient, Topic } from "java:io.micronaut.gcp.pubsub.annotation";
import { provided } from "micronaut";
import { Order } from "../support/Order";
//end::imports[]

//tag::clazz[]
@PubSubClient
export abstract class OrderClient {

    @Topic({ value: "orders", endpoint: "us-central1-pubsub.googleapis.com:443" }) // <1>
    send(order: Order, @OrderingKey key: string): Promise<void> { // <2>
        return provided();
    }
}
//end::clazz[]
