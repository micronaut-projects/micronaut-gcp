# tag::imports[]
from jakarta.inject import Singleton
from java.io import ByteArrayInputStream, ByteArrayOutputStream, ObjectInputFilter, ObjectInputStream, ObjectOutputStream
from micronaut.core.serialize.exceptions import SerializationException
from micronaut.core.type import Argument
from micronaut.gcp.pubsub.serdes import PubSubMessageSerDes
# end::imports[]


# tag::clazz[]
@Singleton  # <1>
class JavaMessageSerDes(PubSubMessageSerDes):

    def supportedType(self) -> str:  # <2>
        return "application/x.java"

    def deserialize(self, data: bytes, type: Argument) -> object:
        bin = ByteArrayInputStream(data)
        try:
            reader = ObjectInputStream(bin)
            declared_type = ObjectInputFilter.allowFilter(  # <3>
                lambda clazz: clazz == type.getType(), ObjectInputFilter.Status.REJECTED)
            reader.setObjectInputFilter(ObjectInputFilter.merge(declared_type, reader.getObjectInputFilter()))
            return type.getType().cast(reader.readObject())
        except Exception as e:
            raise SerializationException("Failed to deserialize object", e)

    def serialize(self, data: object) -> bytes:
        baos = ByteArrayOutputStream()
        try:
            writer = ObjectOutputStream(baos)
            writer.writeObject(data)
        except Exception as e:
            raise SerializationException("Failed to serialize object", e)
        return baos.toByteArray()
# end::clazz[]
