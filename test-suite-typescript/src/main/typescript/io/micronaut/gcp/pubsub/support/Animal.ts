import { Serdeable } from "java:io.micronaut.serde.annotation";

// The XmlMapper needs the constructor without arguments
@Serdeable
export class Animal {

    constructor();
    constructor(name: string);
    constructor(public name: string = "") {
    }
}
