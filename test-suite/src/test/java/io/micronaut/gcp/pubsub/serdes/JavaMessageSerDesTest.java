/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.gcp.pubsub.serdes;

import io.micronaut.core.serialize.exceptions.SerializationException;
import io.micronaut.core.type.Argument;
import io.micronaut.gcp.pubsub.support.Animal;
import org.junit.jupiter.api.Test;

import java.io.InvalidClassException;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JavaMessageSerDesTest {

    private final JavaMessageSerDes serDes = new JavaMessageSerDes();

    @Test
    void readsTheDeclaredType() {
        byte[] data = serDes.serialize(new Animal("cat"));

        Animal animal = assertInstanceOf(Animal.class, serDes.deserialize(data, Argument.of(Animal.class)));

        assertEquals("cat", animal.getName());
    }

    @Test
    void rejectsAnyOtherType() {
        assertInstanceOf(InvalidClassException.class, assertRejected(new ArrayList<>()).getCause());
        // filters do not see strings
        assertInstanceOf(ClassCastException.class, assertRejected("cat").getCause());
    }

    private SerializationException assertRejected(Object value) {
        byte[] data = serDes.serialize(value);

        return assertThrows(SerializationException.class, () -> serDes.deserialize(data, Argument.of(Animal.class)));
    }
}
