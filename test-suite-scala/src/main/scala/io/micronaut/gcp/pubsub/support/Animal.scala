package io.micronaut.gcp.pubsub.support

import io.micronaut.serde.annotation.Serdeable

import scala.beans.BeanProperty

// Jackson, which reads and writes the XML messages, needs a no-argument constructor and bean properties
@Serdeable
class Animal(@BeanProperty var name: String) extends Serializable:

  def this() = this(null)
