package io.micronaut.gcp.tracing.graal;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Bean;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.context.annotation.Requires;
import io.micronaut.gcp.tracing.zipkin.StackdriverSenderFactory;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import zipkin2.Endpoint;
import zipkin2.Span;
import zipkin2.reporter.Sender;
import zipkin2.reporter.stackdriver.zipkin.StackdriverEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Sends a span through the shaded Netty of gRPC. Nothing listens on the other end, so the send has to fail as
 * unavailable: a native image that lacks some Netty or authentication metadata fails in another way, or does not build.
 */
class StackdriverSenderNativeTest {

    private static final String SPEC_NAME = "StackdriverSenderNativeTest";

    @Test
    void sendsSpansThroughShadedNetty(@TempDir Path directory) throws Exception {
        Path credentials = directory.resolve("credentials.json");
        Files.writeString(credentials, serviceAccount());
        try (ApplicationContext context = ApplicationContext.run(Map.of(
                "spec.name", SPEC_NAME,
                "gcp.project-id", "test-project",
                "gcp.credentials.location", credentials.toString(),
                "tracing.zipkin.enabled", true))) {
            Sender sender = context.getBean(Sender.class);
            byte[] span = StackdriverEncoder.V2.encode(Span.newBuilder()
                    .traceId("0000000000000001").parentId("1").id("2").name("test").kind(Span.Kind.SERVER)
                    .localEndpoint(Endpoint.newBuilder().serviceName("server").ip("127.0.0.1").port(8080).build())
                    .remoteEndpoint(Endpoint.newBuilder().serviceName("client").ip("127.0.0.1").build())
                    .timestamp(1).duration(1)
                    .addAnnotation(1, "started").putTag("http.method", "GET").putTag("error", "failed")
                    .build());

            Exception e = assertThrows(Exception.class, () -> sender.send(List.of(span)));

            assertEquals(Status.Code.UNAVAILABLE, Status.fromThrowable(e).getCode(), e::toString);
        }
    }

    private static String serviceAccount() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        String key = Base64.getEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded());
        return """
                {
                  "type": "service_account",
                  "project_id": "test-project",
                  "private_key_id": "test",
                  "private_key": "-----BEGIN PRIVATE KEY-----\\n%s\\n-----END PRIVATE KEY-----\\n",
                  "client_email": "test@test-project.iam.gserviceaccount.com",
                  "client_id": "1",
                  "token_uri": "http://localhost:1/token"
                }
                """.formatted(key);
    }

    @Factory
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class UnreachableChannelFactory {

        @Singleton
        @Bean(preDestroy = "shutdownNow")
        @Named("stackdriverTraceSenderChannel")
        @Replaces(value = ManagedChannel.class, named = "stackdriverTraceSenderChannel", factory = StackdriverSenderFactory.class)
        ManagedChannel channel() {
            return ManagedChannelBuilder.forTarget("localhost:1").build();
        }
    }
}
