import { Argument } from "java:io.micronaut.core.type";
import { PubSubMessageSerDes } from "java:io.micronaut.gcp.pubsub.serdes";
import { MediaType } from "java:io.micronaut.http";
import { Named, Singleton } from "java:jakarta.inject";
import { XmlMapper } from "java:tools.jackson.dataformat.xml";
import type { bytes } from "micronaut";

@Singleton
export class XmlMessageSerDes implements PubSubMessageSerDes {

    constructor(@Named("xml") private readonly xmlMapper: XmlMapper) {
    }

    supportedType(): string {
        return MediaType.APPLICATION_XML;
    }

    deserialize(data: bytes, type: Argument<any>): any {
        return this.xmlMapper.readValue(data, type.getType());
    }

    serialize(data: any): bytes {
        return this.xmlMapper.writeValueAsBytes(data);
    }
}
