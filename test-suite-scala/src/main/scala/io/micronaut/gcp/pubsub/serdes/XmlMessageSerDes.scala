package io.micronaut.gcp.pubsub.serdes

import io.micronaut.core.serialize.exceptions.SerializationException
import io.micronaut.core.`type`.Argument
import io.micronaut.http.MediaType
import jakarta.inject.Named
import jakarta.inject.Singleton
import tools.jackson.core.JacksonException
import tools.jackson.dataformat.xml.XmlMapper

@Singleton
class XmlMessageSerDes(@Named("xml") xmlMapper: XmlMapper) extends PubSubMessageSerDes:

  override def deserialize(data: Array[Byte], argument: Argument[?]): Object =
    try
      xmlMapper.readValue(data, argument.getType).asInstanceOf[Object]
    catch
      case e: JacksonException => throw SerializationException("Failed to deserialize PubSub message as XML", e)

  override def serialize(data: Object): Array[Byte] =
    try
      xmlMapper.writeValueAsBytes(data)
    catch
      case e: JacksonException => throw SerializationException("Failed to serialize PubSub message as XML", e)

  override def supportedType: String = MediaType.APPLICATION_XML
