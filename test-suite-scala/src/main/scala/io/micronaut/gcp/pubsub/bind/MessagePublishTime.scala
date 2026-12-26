package io.micronaut.gcp.pubsub.bind

//tag::imports[]
import io.micronaut.core.bind.annotation.Bindable

import java.lang.annotation.Annotation
import java.lang.annotation.ElementType
import java.lang.annotation.Retention
import java.lang.annotation.RetentionPolicy
import java.lang.annotation.Target
import scala.annotation.StaticAnnotation
//end::imports[]

// tag::clazz[]
@Retention(RetentionPolicy.RUNTIME)
@Target(Array(ElementType.PARAMETER))
@Bindable // <1>
class MessagePublishTime extends StaticAnnotation, Annotation:
  override def annotationType(): Class[? <: Annotation] = classOf[MessagePublishTime]
// end::clazz[]
