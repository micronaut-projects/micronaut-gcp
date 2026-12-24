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
        for value in (ArrayList(), "a string, which filters do not see"):
            try:
                ser_des.deserialize(ser_des.serialize(value), Argument.of(Date))
            except SerializationException:
                continue
            assert False, "a type that was not declared was deserialized"
