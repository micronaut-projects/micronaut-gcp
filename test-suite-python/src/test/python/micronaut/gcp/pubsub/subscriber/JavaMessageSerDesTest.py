import java
from java.io import InvalidClassException
from java.lang import ClassCastException
from java.util import ArrayList, Date
from micronaut.core.serialize.exceptions import SerializationException
from micronaut.core.type import Argument
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test

from micronaut.gcp.pubsub.serdes.JavaMessageSerDes import JavaMessageSerDes


@MicronautTest
class JavaMessageSerDesTest:

    @Test
    def test_reads_the_declared_type(self):
        ser_des = JavaMessageSerDes()

        assert ser_des.deserialize(ser_des.serialize(Date(42)), Argument.of(Date)).getTime() == 42

    @Test
    def test_rejects_any_other_type(self):
        ser_des = JavaMessageSerDes()
        for value, cause in ((ArrayList(), InvalidClassException),
                             ("a string, which filters do not see", ClassCastException)):
            try:
                ser_des.deserialize(ser_des.serialize(value), Argument.of(Date))
            except SerializationException as e:
                assert java.instanceof(e.getCause(), cause)
                continue
            assert False, "a type that was not declared was deserialized"
