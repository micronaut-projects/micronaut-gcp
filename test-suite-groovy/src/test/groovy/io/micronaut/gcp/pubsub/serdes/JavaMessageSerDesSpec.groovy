package io.micronaut.gcp.pubsub.serdes

import io.micronaut.core.serialize.exceptions.SerializationException
import io.micronaut.core.type.Argument
import io.micronaut.gcp.pubsub.support.Animal
import spock.lang.Specification

class JavaMessageSerDesSpec extends Specification {

    JavaMessageSerDes serDes = new JavaMessageSerDes()

    void "reads the declared type"() {
        when:
        Object animal = serDes.deserialize(serDes.serialize(new Animal("cat")), Argument.of(Animal))

        then:
        animal instanceof Animal
        animal.name == "cat"
    }

    void "rejects any other type"() {
        when:
        serDes.deserialize(serDes.serialize(value), Argument.of(Animal))

        then:
        SerializationException e = thrown()
        cause.isInstance(e.cause)

        where:
        value                                | cause
        new ArrayList<>()                    | InvalidClassException
        "a string, which filters do not see" | ClassCastException
    }
}
