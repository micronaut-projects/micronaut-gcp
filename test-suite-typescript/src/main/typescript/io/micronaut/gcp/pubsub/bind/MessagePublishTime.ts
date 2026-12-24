//tag::imports[]
import { Bindable } from "java:io.micronaut.core.bind.annotation";
import { Documented, ElementType, Retention, RetentionPolicy, Target } from "java:java.lang.annotation";
import { annotation } from "micronaut";
//end::imports[]

// tag::clazz[]
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
@Bindable // <1>
class MessagePublishTimeMembers {
}

export const MessagePublishTime = annotation(MessagePublishTimeMembers);
// end::clazz[]
