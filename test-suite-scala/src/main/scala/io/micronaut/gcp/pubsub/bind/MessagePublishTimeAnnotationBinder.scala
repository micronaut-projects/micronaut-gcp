package io.micronaut.gcp.pubsub.bind

//tag::imports[]
import com.google.protobuf.util.Timestamps
import io.micronaut.core.bind.ArgumentBinder.BindingResult
import io.micronaut.core.convert.ArgumentConversionContext
import io.micronaut.core.convert.ConversionService
import jakarta.inject.Singleton
//end::imports[]

// tag::clazz[]
@Singleton // <1>
class MessagePublishTimeAnnotationBinder(conversionService: ConversionService) // <3>
  extends PubSubAnnotatedArgumentBinder[MessagePublishTime]: // <2>

  override def getAnnotationType: Class[MessagePublishTime] = classOf[MessagePublishTime]

  override def bind(context: ArgumentConversionContext[Object], source: PubSubConsumerState): BindingResult[Object] =
    val epochMillis = Long.box(Timestamps.toMillis(source.getPubsubMessage.getPublishTime)) // <4>
    () => conversionService.convert(epochMillis, context) // <5>
// end::clazz[]
