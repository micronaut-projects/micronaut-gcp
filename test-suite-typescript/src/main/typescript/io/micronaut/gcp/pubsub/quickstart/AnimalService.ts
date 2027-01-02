//tag::imports[]
import { Singleton } from "java:jakarta.inject";
import type { bytes } from "micronaut";
import { Animal } from "../support/Animal";
import { AnimalClient } from "./AnimalClient";
// end::imports[]

// tag::clazz[]
@Singleton
export class AnimalService {

    constructor(private readonly animalClient: AnimalClient) { // <1>
    }

    async someBusinessMethod(animal: Animal): Promise<void> {
        const serializedBody = this.serialize(animal);
        await this.animalClient.send(serializedBody);
    }

    private serialize(animal: Animal): bytes { // <2>
        return new TextEncoder().encode(JSON.stringify(animal));
    }
}
// end::clazz[]
