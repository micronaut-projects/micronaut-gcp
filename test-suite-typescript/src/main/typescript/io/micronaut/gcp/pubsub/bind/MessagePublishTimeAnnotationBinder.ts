//tag::imports[]
import { Timestamps } from "java:com.google.protobuf.util";
import { ArgumentConversionContext, ConversionService } from "java:io.micronaut.core.convert";
import { PubSubAnnotatedArgumentBinder, PubSubConsumerState } from "java:io.micronaut.gcp.pubsub.bind";
import { Singleton } from "java:jakarta.inject";
import type { JavaClass } from "micronaut";
import { MessagePublishTime } from "./MessagePublishTime";
//end::imports[]

// tag::clazz[]
@Singleton // <1>
export class MessagePublishTimeAnnotationBinder implements PubSubAnnotatedArgumentBinder.Required<typeof MessagePublishTime> { // <2>

    constructor(private readonly conversionService: ConversionService) { // <3>
    }

    getAnnotationType(): JavaClass<typeof MessagePublishTime> {
        return MessagePublishTime;
    }

    bind(context: ArgumentConversionContext<any>, source: PubSubConsumerState) {
        const epochMillis = Timestamps.toMillis(source.getPubsubMessage().getPublishTime()); // <4>
        return () => this.conversionService.convert(epochMillis, context); // <5>
    }
}
// end::clazz[]
