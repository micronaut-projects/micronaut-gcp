package io.micronaut.gcp.pubsub.serdes

//tag::imports[]
import io.micronaut.core.serialize.exceptions.SerializationException
import io.micronaut.core.`type`.Argument
import jakarta.inject.Singleton

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.ObjectInputFilter
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
//end::imports[]

// tag::clazz[]
@Singleton // <1>
class JavaMessageSerDes extends PubSubMessageSerDes:

  override def supportedType: String = // <2>
    "application/x.java"

  override def deserialize(data: Array[Byte], argument: Argument[?]): Object =
    try
      val reader = ObjectInputStream(ByteArrayInputStream(data))
      // Accept only the declared type, in addition to the checks of a filter configured for the JVM
      val declaredType = ObjectInputFilter.allowFilter(
        clazz => clazz == argument.getType, ObjectInputFilter.Status.REJECTED)
      reader.setObjectInputFilter(ObjectInputFilter.merge(declaredType, reader.getObjectInputFilter))
      argument.getType.cast(reader.readObject())
    catch
      case e: Exception => throw SerializationException("Failed to deserialize object", e)

  override def serialize(data: Object): Array[Byte] =
    val output = ByteArrayOutputStream()
    try
      ObjectOutputStream(output).writeObject(data)
    catch
      case e: IOException => throw SerializationException("Failed to serialize object", e)
    output.toByteArray
// end::clazz[]
