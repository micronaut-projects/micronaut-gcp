import { Serdeable } from "java:io.micronaut.serde.annotation";
import type { int } from "micronaut";

@Serdeable
export class Order {

    constructor(readonly quantity: int, readonly symbol: string) {
    }
}
