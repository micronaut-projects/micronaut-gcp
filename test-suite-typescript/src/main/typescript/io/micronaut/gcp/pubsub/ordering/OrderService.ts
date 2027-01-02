//tag::imports[]
import { Singleton } from "java:jakarta.inject";
import { Order } from "../support/Order";
import { OrderClient } from "./OrderClient";
//end::imports[]

//tag::clazz[]
@Singleton
export class OrderService {

    constructor(private readonly client: OrderClient) {
    }

    async placeOrder(): Promise<void> {
        const order = new Order(100, "GOOG");
        await this.client.send(order, order.symbol);
    }
}
//end::clazz[]
