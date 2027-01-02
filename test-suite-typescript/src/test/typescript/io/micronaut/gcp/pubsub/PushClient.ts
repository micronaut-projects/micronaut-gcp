import { PushRequest } from "java:io.micronaut.gcp.pubsub.push";
import { HttpRequest, HttpStatus } from "java:io.micronaut.http";
import { HttpClient } from "java:io.micronaut.http.client";
import { Client } from "java:io.micronaut.http.client.annotation";
import { HttpClientResponseException } from "java:io.micronaut.http.client.exceptions";
import { Singleton } from "java:jakarta.inject";
import { Base64, HashMap } from "java:java.util";
import type { bytes } from "micronaut";

// Sends a message as Pub/Sub does for a push subscription
@Singleton
export class PushClient {

    constructor(@Client("/") private readonly client: HttpClient) {
    }

    async push(subscription: string, data: bytes): Promise<HttpStatus> {
        const request = new PushRequest(`projects/test-project/subscriptions/${subscription}`,
            new PushRequest.PushMessage(new HashMap<string, string>(), Base64.getEncoder().encodeToString(data), "1", "2021-02-26T19:13:55.749Z"));
        try {
            const response = await this.client.exchange(HttpRequest.POST("/push", request));
            return response!.getStatus();
        } catch (e) {
            if (e instanceof HttpClientResponseException) {
                return e.getResponse().getStatus();
            }
            throw e;
        }
    }
}
