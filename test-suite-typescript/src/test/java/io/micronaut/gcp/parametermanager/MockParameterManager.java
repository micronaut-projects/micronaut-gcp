package io.micronaut.gcp.parametermanager;

import com.google.cloud.parametermanager.v1.ParameterManagerClient;
import com.google.cloud.parametermanager.v1.ParameterVersion;
import com.google.cloud.parametermanager.v1.ParameterVersionName;
import com.google.cloud.parametermanager.v1.ParameterVersionPayload;
import com.google.protobuf.ByteString;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.context.annotation.Requires;
import io.micronaut.gcp.parametermanager.client.DefaultParameterManagerAccessClient;
import io.micronaut.gcp.parametermanager.client.ParameterManagerAccessClient;
import io.micronaut.gcp.parametermanager.client.VersionedParameter;
import jakarta.inject.Singleton;
import org.mockito.Mockito;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clients of the Parameter Manager that note which parameters were read.
 */
@Factory
@Requires(property = "spec.name", value = "ParameterManagerTest")
public class MockParameterManager {

    @Singleton
    Requests requests() {
        return new Requests(ConcurrentHashMap.newKeySet());
    }

    @Singleton
    @Replaces(ParameterManagerClient.class)
    ParameterManagerClient googleClient(Requests requests) {
        return Mockito.mock(ParameterManagerClient.class, invocation -> {
            if (invocation.getArguments().length == 1 && invocation.getArgument(0) instanceof ParameterVersionName name) {
                requests.names().add(name.toString());
                return ParameterVersion.newBuilder()
                    .setPayload(ParameterVersionPayload.newBuilder().setData(ByteString.copyFromUtf8("value")))
                    .build();
            }
            return null;
        });
    }

    @Singleton
    @Replaces(DefaultParameterManagerAccessClient.class)
    ParameterManagerAccessClient client(Requests requests) {
        return new ParameterManagerAccessClient() {
            @Override
            public Publisher<VersionedParameter> getParameter(String name, String version) {
                return getParameter(name, version, "gcp-test-suite");
            }

            @Override
            public Publisher<VersionedParameter> getParameter(String name, String version, String projectId) {
                return Mono.fromRunnable(() -> requests.names().add(projectId + "/" + name + "/" + version));
            }

            @Override
            public Publisher<VersionedParameter> getRenderedParameter(String name, String version) {
                return getRenderedParameter(name, version, "gcp-test-suite");
            }

            @Override
            public Publisher<VersionedParameter> getRenderedParameter(String name, String version, String projectId) {
                return Mono.fromRunnable(() -> requests.names().add(projectId + "/" + name + "/" + version + "/rendered"));
            }
        };
    }

    /**
     * @param names The names of the parameters that were read
     */
    public record Requests(Set<String> names) {
    }
}
