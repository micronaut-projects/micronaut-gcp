/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.gcp.pubsub.dev;

import io.micronaut.context.ApplicationContext;
import io.micronaut.dev.tck.ReloadHarness;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Publishes in development mode through a publisher factory of the application that replaces the default one and
 * needs neither the channel nor the credentials of Google Cloud, which are disabled: the publishers development mode
 * retains are built on those of the default factory, and are not resolved for another factory.
 */
class ReplacementPublisherFactoryTest {

    private static final String RETAINED_PUBLISHERS = "io.micronaut.gcp.pubsub.support.RetainedPublishers";

    private static final String FACTORY = """
        package example;

        import com.google.api.core.ApiFuture;
        import com.google.api.core.ApiFutures;
        import com.google.cloud.pubsub.v1.PublisherInterface;
        import com.google.pubsub.v1.PubsubMessage;
        import io.micronaut.context.annotation.Replaces;
        import io.micronaut.gcp.pubsub.support.DefaultPublisherFactory;
        import io.micronaut.gcp.pubsub.support.PublisherFactory;
        import io.micronaut.gcp.pubsub.support.PublisherFactoryConfig;
        import jakarta.inject.Singleton;

        import java.util.List;
        import java.util.concurrent.CopyOnWriteArrayList;

        @Singleton
        @Replaces(DefaultPublisherFactory.class)
        public class RecordingPublisherFactory implements PublisherFactory {
            private final List<String> published = new CopyOnWriteArrayList<>();

            @Override
            public PublisherInterface createPublisher(PublisherFactoryConfig config) {
                return new PublisherInterface() {
                    @Override
                    public ApiFuture<String> publish(PubsubMessage message) {
                        published.add(message.getData().toStringUtf8());
                        return ApiFutures.immediateFuture("id-" + published.size());
                    }
                };
            }

            public List<String> published() {
                return published;
            }
        }
        """;

    private static final String CLIENT = """
        package example;

        import io.micronaut.gcp.pubsub.annotation.PubSubClient;
        import io.micronaut.gcp.pubsub.annotation.Topic;

        @PubSubClient
        public interface Client {
            @Topic("replaced")
            String send(byte[] data);
        }
        """;

    @TempDir
    Path project;

    @Test
    void aReplacementFactoryPublishesWithTheGoogleCredentialsDisabled() throws Exception {
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            harness.property("gcp.project-id", "dev-project");
            harness.property("gcp.credentials.enabled", "false");
            harness.source("example.RecordingPublisherFactory", FACTORY);
            harness.source("example.Client", CLIENT);
            harness.start();
            ApplicationContext context = harness.context();

            Class<?> clientType = type(context, "example.Client");
            Object id = clientType.getMethod("send", byte[].class).invoke(context.getBean(clientType), (Object) "one".getBytes(StandardCharsets.UTF_8));

            assertEquals("id-1", id);
            Object factory = context.getBean(type(context, "example.RecordingPublisherFactory"));
            assertEquals(List.of("one"), factory.getClass().getMethod("published").invoke(factory));
            assertTrue(context.getActiveBeanRegistrations(type(context, RETAINED_PUBLISHERS)).isEmpty(),
                "the publishers of the default factory are not resolved for another factory");
        }
    }

    private static Class<?> type(ApplicationContext context, String className) {
        try {
            return Class.forName(className, true, context.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new AssertionError(className + " is not in the application", e);
        }
    }
}
