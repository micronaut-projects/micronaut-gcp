package io.micronaut.gcp.secretmanager;

import com.google.cloud.secretmanager.v1.AccessSecretVersionRequest;
import com.google.cloud.secretmanager.v1.AccessSecretVersionResponse;
import com.google.cloud.secretmanager.v1.SecretManagerServiceClient;
import com.google.cloud.secretmanager.v1.SecretPayload;
import com.google.protobuf.ByteString;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.context.annotation.Requires;
import io.micronaut.gcp.secretmanager.client.DefaultSecretManagerClient;
import io.micronaut.gcp.secretmanager.client.SecretManagerClient;
import io.micronaut.gcp.secretmanager.client.VersionedSecret;
import jakarta.inject.Singleton;
import org.mockito.Mockito;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clients of the Secret Manager that note which secrets were read.
 */
@Factory
@Requires(property = "spec.name", value = "SecretManagerTest")
public class MockSecretManager {

    @Singleton
    Requests requests() {
        return new Requests(ConcurrentHashMap.newKeySet());
    }

    @Singleton
    @Replaces(SecretManagerServiceClient.class)
    SecretManagerServiceClient googleClient(Requests requests) {
        return Mockito.mock(SecretManagerServiceClient.class, invocation -> {
            if (invocation.getArguments().length == 1 && invocation.getArgument(0) instanceof AccessSecretVersionRequest request) {
                requests.names().add(request.getName());
                return AccessSecretVersionResponse.newBuilder()
                    .setPayload(SecretPayload.newBuilder().setData(ByteString.copyFromUtf8("value")))
                    .build();
            }
            return null;
        });
    }

    @Singleton
    @Replaces(DefaultSecretManagerClient.class)
    SecretManagerClient client(Requests requests) {
        return new SecretManagerClient() {
            @Override
            public Publisher<VersionedSecret> getSecret(String secretId) {
                return getSecret(secretId, "latest");
            }

            @Override
            public Publisher<VersionedSecret> getSecret(String secretId, String version) {
                return getSecret(secretId, version, "gcp-test-suite");
            }

            @Override
            public Publisher<VersionedSecret> getSecret(String secretId, String version, String projectId) {
                return Mono.fromRunnable(() -> requests.names().add(projectId + "/" + secretId + "/" + version));
            }
        };
    }

    /**
     * @param names The names of the secrets that were read
     */
    public record Requests(Set<String> names) {
    }
}
