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

import com.google.api.core.ApiService;
import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.grpc.GrpcTransportChannel;
import com.google.api.gax.rpc.FixedTransportChannelProvider;
import com.google.api.gax.rpc.TransportChannelProvider;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.cloud.pubsub.v1.PublisherInterface;
import com.google.cloud.pubsub.v1.Subscriber;
import com.google.pubsub.v1.ProjectSubscriptionName;
import io.grpc.ManagedChannel;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.reload.ClassChange;
import io.micronaut.context.reload.ClassChangeEvent;
import io.micronaut.context.reload.ReloadStrategy;
import io.micronaut.dev.tck.ReloadHarness;
import io.micronaut.dev.tck.ReloadTck;
import io.micronaut.gcp.Modules;
import io.micronaut.gcp.pubsub.bind.DefaultSubscriberFactory;
import io.micronaut.gcp.pubsub.bind.SubscriberFactory;
import io.micronaut.gcp.pubsub.serdes.PubSubMessageSerDes;
import io.micronaut.gcp.pubsub.serdes.PubSubMessageSerDesRegistry;
import io.micronaut.inject.qualifiers.Qualifiers;
import io.micronaut.scheduling.TaskExecutors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs an application with a Pub/Sub listener and a Pub/Sub client through the development runtime, against the
 * Pub/Sub emulator, and restarts it. Development mode keeps the channel provider, with the channel of the emulator,
 * the credentials provider, the executor services the publishers run on and the publishers across the restart; the
 * subscribers of the stopped generation are removed as it stops, and the next generation subscribes again on the same
 * channel, so that it receives each message once and the stopped one none. A change under {@code gcp} releases what
 * was kept.
 */
class PubSubReloadTest {

    private static final String RETAINED_PUBLISHERS = "io.micronaut.gcp.pubsub.support.RetainedPublishers";

    private static final String LISTENER = """
        package example;

        import io.micronaut.gcp.pubsub.annotation.PubSubListener;
        import io.micronaut.gcp.pubsub.annotation.Subscription;

        import java.nio.charset.StandardCharsets;
        import java.util.List;
        import java.util.concurrent.CopyOnWriteArrayList;

        @PubSubListener
        public class Listener {
            private final List<String> received = new CopyOnWriteArrayList<>();

            @Subscription("%s")
            void receive(byte[] data) {
                received.add("%s " + new String(data, StandardCharsets.UTF_8));
            }

            public List<String> received() {
                return received;
            }
        }
        """;

    private static final String CLIENT = """
        package example;

        import io.micronaut.gcp.pubsub.annotation.PubSubClient;
        import io.micronaut.gcp.pubsub.annotation.Topic;

        @PubSubClient
        public interface Client {
            @Topic("%s")
            String send(byte[] data);
        }
        """;

    /**
     * A serializer a factory method produces, which tells how many times the method ran.
     */
    private static final String SERDES_FACTORY = """
        package example;

        import io.micronaut.context.annotation.Factory;
        import io.micronaut.core.type.Argument;
        import io.micronaut.gcp.pubsub.serdes.PubSubMessageSerDes;
        import jakarta.inject.Singleton;

        import java.nio.charset.StandardCharsets;
        import java.util.concurrent.atomic.AtomicInteger;

        @Factory
        public class SerDesFactory {
            private static final AtomicInteger BUILT = new AtomicInteger();

            @Singleton
            PubSubMessageSerDes tagged() {
                int built = BUILT.incrementAndGet();
                return new PubSubMessageSerDes() {
                    @Override
                    public Object deserialize(byte[] data, Argument<?> type) {
                        return new String(data, StandardCharsets.UTF_8);
                    }

                    @Override
                    public byte[] serialize(Object data) {
                        return ("built " + built + ": " + data).getBytes(StandardCharsets.UTF_8);
                    }

                    @Override
                    public String supportedType() {
                        return "application/x-tagged";
                    }
                };
            }
        }
        """;

    private static final String TAGGED_CLIENT = """
        package example;

        import io.micronaut.gcp.pubsub.annotation.PubSubClient;
        import io.micronaut.gcp.pubsub.annotation.Topic;

        @PubSubClient
        public interface TaggedClient {
            @Topic(value = "%s", contentType = "application/x-tagged")
            String send(String data);
        }
        """;

    /**
     * A subscriber factory of the application, written before development mode, which implements only
     * {@code createSubscriber}, and counts the subscribers it creates. The argument is an annotation of the class, if any.
     */
    private static final String CREATING_SUBSCRIBER_FACTORY = """
        package example;

        import com.google.api.gax.core.CredentialsProvider;
        import com.google.api.gax.rpc.TransportChannelProvider;
        import com.google.cloud.pubsub.v1.Subscriber;
        import com.google.cloud.pubsub.v1.SubscriberInterface;
        import io.micronaut.context.annotation.Replaces;
        import io.micronaut.gcp.Modules;
        import io.micronaut.gcp.pubsub.bind.DefaultSubscriberFactory;
        import io.micronaut.gcp.pubsub.bind.SubscriberFactory;
        import io.micronaut.gcp.pubsub.bind.SubscriberFactoryConfig;
        import jakarta.annotation.PreDestroy;
        import jakarta.inject.Named;
        import jakarta.inject.Singleton;

        import java.util.List;
        import java.util.concurrent.CopyOnWriteArrayList;
        import java.util.concurrent.atomic.AtomicInteger;

        %s
        @Singleton
        @Replaces(DefaultSubscriberFactory.class)
        public class CreatingSubscriberFactory implements SubscriberFactory {
            public static final AtomicInteger CREATED = new AtomicInteger();
            private final List<Subscriber> subscribers = new CopyOnWriteArrayList<>();
            private final TransportChannelProvider channelProvider;
            private final CredentialsProvider credentialsProvider;

            public CreatingSubscriberFactory(@Named(Modules.PUBSUB) TransportChannelProvider channelProvider,
                                             @Named(Modules.PUBSUB) CredentialsProvider credentialsProvider) {
                this.channelProvider = channelProvider;
                this.credentialsProvider = credentialsProvider;
            }

            @Override
            public SubscriberInterface createSubscriber(SubscriberFactoryConfig config) {
                Subscriber subscriber = Subscriber.newBuilder(config.getSubscriptionName(), config.getReceiver())
                    .setChannelProvider(channelProvider)
                    .setCredentialsProvider(credentialsProvider)
                    .build();
                subscribers.add(subscriber);
                CREATED.incrementAndGet();
                subscriber.startAsync().awaitRunning();
                return subscriber;
            }

            @PreDestroy
            void close() {
                for (Subscriber subscriber : subscribers) {
                    subscriber.stopAsync().awaitTerminated();
                }
            }
        }
        """;

    /**
     * An around advice, which a class it annotates gets a proxy for: the proxy declares the methods of the class,
     * including those it inherits, and forwards them.
     */
    private static final String TRACED = """
        package example;

        import io.micronaut.aop.Around;

        import java.lang.annotation.ElementType;
        import java.lang.annotation.Retention;
        import java.lang.annotation.RetentionPolicy;
        import java.lang.annotation.Target;

        @Around
        @Retention(RetentionPolicy.RUNTIME)
        @Target({ElementType.TYPE, ElementType.METHOD})
        public @interface Traced {
        }
        """;

    /**
     * A subclass of the default subscriber factory, written before development mode, which creates and tracks its
     * subscribers itself, and counts them: the removal it inherits does not find them.
     */
    private static final String SUBCLASSED_SUBSCRIBER_FACTORY = """
        package example;

        import com.google.api.gax.core.CredentialsProvider;
        import com.google.api.gax.rpc.TransportChannelProvider;
        import com.google.cloud.pubsub.v1.Subscriber;
        import io.micronaut.context.BeanContext;
        import io.micronaut.context.annotation.Replaces;
        import io.micronaut.gcp.Modules;
        import io.micronaut.gcp.pubsub.bind.DefaultSubscriberFactory;
        import io.micronaut.gcp.pubsub.bind.SubscriberFactoryConfig;
        import jakarta.annotation.PreDestroy;
        import jakarta.inject.Named;
        import jakarta.inject.Singleton;

        import java.util.List;
        import java.util.concurrent.CopyOnWriteArrayList;
        import java.util.concurrent.atomic.AtomicInteger;

        @Singleton
        @Replaces(DefaultSubscriberFactory.class)
        public class CreatingSubscriberFactory extends DefaultSubscriberFactory {
            public static final AtomicInteger CREATED = new AtomicInteger();
            private final List<Subscriber> subscribers = new CopyOnWriteArrayList<>();
            private final TransportChannelProvider channelProvider;
            private final CredentialsProvider credentialsProvider;

            public CreatingSubscriberFactory(@Named(Modules.PUBSUB) TransportChannelProvider channelProvider,
                                             @Named(Modules.PUBSUB) CredentialsProvider credentialsProvider,
                                             BeanContext beanContext) {
                super(channelProvider, credentialsProvider, beanContext);
                this.channelProvider = channelProvider;
                this.credentialsProvider = credentialsProvider;
            }

            @Override
            public Subscriber createSubscriber(SubscriberFactoryConfig config) {
                Subscriber subscriber = Subscriber.newBuilder(config.getSubscriptionName(), config.getReceiver())
                    .setChannelProvider(channelProvider)
                    .setCredentialsProvider(credentialsProvider)
                    .build();
                subscribers.add(subscriber);
                CREATED.incrementAndGet();
                subscriber.startAsync().awaitRunning();
                return subscriber;
            }

            @PreDestroy
            @Override
            public void close() throws Exception {
                for (Subscriber subscriber : subscribers) {
                    subscriber.stopAsync().awaitTerminated();
                }
                super.close();
            }
        }
        """;

    private static final String TRACED_INTERCEPTOR = """
        package example;

        import io.micronaut.aop.InterceptorBean;
        import io.micronaut.aop.MethodInterceptor;
        import io.micronaut.aop.MethodInvocationContext;
        import jakarta.inject.Singleton;

        @Singleton
        @InterceptorBean(Traced.class)
        public class TracedInterceptor implements MethodInterceptor<Object, Object> {
            @Override
            public Object intercept(MethodInvocationContext<Object, Object> context) {
                return context.proceed();
            }
        }
        """;

    private static PubSubEmulator emulator;

    @TempDir
    Path project;

    @BeforeAll
    static void startEmulator() throws Exception {
        emulator = new PubSubEmulator();
    }

    @AfterAll
    static void stopEmulator() throws Exception {
        if (emulator != null) {
            emulator.close();
        }
    }

    @Test
    void aRestartKeepsTheChannelExecutorsAndPublishersAndTheNextGenerationReceivesEachMessageOnce() throws Exception {
        PubSubEmulator.Names names = emulator.create("restart");
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            properties(harness);
            harness.source("example.Listener", LISTENER.formatted(names.subscription(), "first"));
            harness.source("example.Client", CLIENT.formatted(names.topic()));
            harness.start();
            assertReloaderPresent(harness.context());

            send(harness.context(), "one");
            awaitTrue("the first generation receives", () -> received(harness.context()).contains("first one"));

            ApplicationContext first = harness.context();
            TransportChannelProvider channelProvider = first.getBean(TransportChannelProvider.class, Qualifiers.byName(Modules.PUBSUB));
            ManagedChannel channel = channel(channelProvider);
            CredentialsProvider credentialsProvider = first.getBean(CredentialsProvider.class, Qualifiers.byName(Modules.PUBSUB));
            ExecutorService scheduled = unwrap(first.getBean(ExecutorService.class, Qualifiers.byName(TaskExecutors.SCHEDULED)));
            Object retainedPublishers = first.getBean(type(first, RETAINED_PUBLISHERS));
            List<PublisherInterface> publishers = publishers(retainedPublishers);
            assertEquals(1, publishers.size());
            PublisherInterface publisher = publishers.get(0);
            List<String> firstReceived = received(first);
            first = null;

            harness.source("example.Listener", LISTENER.formatted(names.subscription(), "second"));
            long reloadStarted = System.nanoTime();
            harness.reload();
            long reloaded = System.nanoTime();
            assertEquals(2, harness.generation());
            ApplicationContext second = harness.context();
            assertReloaderPresent(second);

            // the channel provider with its channel, the credentials provider, the executor service the publisher runs
            // on and the publishers are those of the first generation
            for (Object retained : List.of(channelProvider, credentialsProvider, retainedPublishers)) {
                ReloadTck.assertRetained(harness, retained);
            }
            assertSame(channelProvider, second.getBean(TransportChannelProvider.class, Qualifiers.byName(Modules.PUBSUB)));
            assertSame(channel, channel(second.getBean(TransportChannelProvider.class, Qualifiers.byName(Modules.PUBSUB))));
            assertFalse(channel.isShutdown());
            // the adopted executor service is instrumented again, as the listeners of a retained bean run again: the
            // executor service it instruments is the retained one
            assertSame(scheduled, unwrap(second.getBean(ExecutorService.class, Qualifiers.byName(TaskExecutors.SCHEDULED))));
            assertFalse(scheduled.isShutdown());

            // the next generation publishes on the publisher of the first one, and receives each message once
            send(second, "two");
            awaitTrue("the second generation receives", () -> received(harness.context()).contains("second two"));
            long received = System.nanoTime();
            System.out.printf("Reloaded in %d ms; the second generation received its first message %d ms after it started%n",
                TimeUnit.NANOSECONDS.toMillis(reloaded - reloadStarted), TimeUnit.NANOSECONDS.toMillis(received - reloaded));
            assertEquals(List.of(publisher), publishers(retainedPublishers));
            // a message received twice would have arrived with the first copy
            Thread.sleep(1000);
            assertEquals(List.of("second two"), received(harness.context()));
            assertEquals(List.of("first one"), firstReceived, "the stopped generation received nothing more");
            second = null;
            channelProvider = null;
            credentialsProvider = null;
            scheduled = null;
            retainedPublishers = null;
            publishers = null;
            publisher = null;

            // neither the subscribers of the first generation, removed as it stopped, nor what development mode kept,
            // keep it reachable
            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aChangeUnderTheGcpPrefixReleasesTheChannelAndThePublishers() throws Exception {
        PubSubEmulator.Names names = emulator.create("release");
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            properties(harness);
            harness.source("example.Listener", LISTENER.formatted(names.subscription(), "first"));
            harness.source("example.Client", CLIENT.formatted(names.topic()));
            harness.start();
            send(harness.context(), "one");
            awaitTrue("the first generation receives", () -> received(harness.context()).contains("first one"));
            TransportChannelProvider[] channelProvider = {harness.context().getBean(TransportChannelProvider.class, Qualifiers.byName(Modules.PUBSUB))};
            ManagedChannel[] channel = {channel(channelProvider[0])};
            Object[] retainedPublishers = {harness.context().getBean(type(harness.context(), RETAINED_PUBLISHERS))};
            PublisherInterface[] publisher = {publishers(retainedPublishers[0]).get(0)};

            // the configuration changes, together with a class, so the application restarts
            StringBuilder changed = new StringBuilder();
            configuration().forEach((key, value) -> changed.append(key).append('=').append(value).append('\n'));
            changed.append("gcp.pubsub.keep-alive-interval-minutes=7\n");
            harness.resource("application.properties", changed.toString());
            harness.source("example.Listener", LISTENER.formatted(names.subscription(), "second"));
            harness.reload();
            assertEquals(2, harness.generation());

            ApplicationContext second = harness.context();
            assertNotSame(channelProvider[0], second.getBean(TransportChannelProvider.class, Qualifiers.byName(Modules.PUBSUB)));
            assertNotSame(retainedPublishers[0], second.getBean(type(second, RETAINED_PUBLISHERS)));
            assertTrue(channel[0].isShutdown(), "the released channel of the emulator is shut down");
            assertTrue(((Publisher) publisher[0]).awaitTermination(10, TimeUnit.SECONDS), "the released publisher is shut down");
            channelProvider[0] = null;
            channel[0] = null;
            retainedPublishers[0] = null;
            publisher[0] = null;

            send(second, "two");
            second = null;
            awaitTrue("the second generation receives on its channel", () -> received(harness.context()).equals(List.of("second two")));
            ReloadTck.assertRetiredGenerationsCollected(harness);
        }
    }

    @Test
    void aListenerChangedInPlaceSubscribesAgainOnTheSameChannel() throws Exception {
        PubSubEmulator.Names names = emulator.create("in-place");
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            properties(harness);
            harness.source("example.Listener", LISTENER.formatted(names.subscription(), "first"));
            harness.source("example.Client", CLIENT.formatted(names.topic()));
            harness.start();
            send(harness.context(), "one");
            awaitTrue("the listener receives", () -> received(harness.context()).contains("first one"));
            Object listener = listener(harness.context());
            TransportChannelProvider channelProvider = harness.context().getBean(TransportChannelProvider.class, Qualifiers.byName(Modules.PUBSUB));
            List<PublisherInterface> publishers = publishers(harness.context().getBean(type(harness.context(), RETAINED_PUBLISHERS)));
            Subscriber subscriber = subscriber(harness.context(), names.subscription());

            changedInPlace(harness, "example.Listener");

            assertEquals(1, harness.generation(), "the application did not restart");
            // two subscribers of one subscription would share its messages: the original one is gone by now
            assertEquals(ApiService.State.TERMINATED, subscriber.state(), "the original subscriber has terminated");
            assertNotSame(subscriber, subscriber(harness.context(), names.subscription()), "a new subscriber replaces it");
            assertNotSame(listener, listener(harness.context()), "the listener bean is recreated");
            assertSame(channelProvider, harness.context().getBean(TransportChannelProvider.class, Qualifiers.byName(Modules.PUBSUB)));
            send(harness.context(), "two");
            awaitTrue("the recreated listener receives", () -> received(harness.context()).contains("first two"));
            // a subscriber left by the previous processor would deliver it to the replaced listener, or a second time
            Thread.sleep(1000);
            assertEquals(List.of("first two"), received(harness.context()));
            assertEquals(List.of("first one"), received(listener), "the replaced listener received nothing more");
            assertEquals(publishers, publishers(harness.context().getBean(type(harness.context(), RETAINED_PUBLISHERS))),
                "a listener change leaves the publishers");
        }
    }

    @Test
    void aSerializerFactoryChangedInPlaceBuildsTheSerializerAgain() throws Exception {
        PubSubEmulator.Names names = emulator.create("serializer");
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            properties(harness);
            harness.source("example.Listener", LISTENER.formatted(names.subscription(), "first"));
            harness.source("example.SerDesFactory", SERDES_FACTORY);
            harness.source("example.TaggedClient", TAGGED_CLIENT.formatted(names.topic()));
            harness.start();
            sendTagged(harness.context(), "one");
            awaitTrue("the listener receives", () -> received(harness.context()).contains("first built 1: one"));

            // the factory method changed: the singleton it produced is built again, and the registry holds the new one
            changedInPlace(harness, "example.SerDesFactory");

            assertEquals(1, harness.generation(), "the application did not restart");
            sendTagged(harness.context(), "two");
            awaitTrue("the next message is serialized by what the factory built again",
                () -> received(harness.context()).contains("first built 2: two"));
        }
    }

    @Test
    void aSubscriberFactoryThatCannotRemoveSubscribersKeepsThemUntilARestart() throws Exception {
        keepsTheSubscribersOfAFactoryThatCannotRemoveThem("custom-factory", CREATING_SUBSCRIBER_FACTORY.formatted(""), false);
    }

    @Test
    void aProxiedSubscriberFactoryThatCannotRemoveSubscribersKeepsThemUntilARestart() throws Exception {
        keepsTheSubscribersOfAFactoryThatCannotRemoveThem("proxied-factory", CREATING_SUBSCRIBER_FACTORY.formatted("@Traced"), true);
    }

    @Test
    void aSubclassOfTheDefaultSubscriberFactoryThatCreatesItsOwnSubscribersKeepsThemUntilARestart() throws Exception {
        keepsTheSubscribersOfAFactoryThatCannotRemoveThem("subclassed-factory", SUBCLASSED_SUBSCRIBER_FACTORY, false);
    }

    private void keepsTheSubscribersOfAFactoryThatCannotRemoveThem(String name, String factory, boolean proxied) throws Exception {
        PubSubEmulator.Names names = emulator.create(name);
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            properties(harness);
            harness.source("example.Listener", LISTENER.formatted(names.subscription(), "first"));
            harness.source("example.Client", CLIENT.formatted(names.topic()));
            harness.source("example.CreatingSubscriberFactory", factory);
            if (proxied) {
                harness.source("example.Traced", TRACED);
                harness.source("example.TracedInterceptor", TRACED_INTERCEPTOR);
            }
            harness.start();
            if (proxied) {
                Class<?> factoryType = harness.context().getBean(SubscriberFactory.class).getClass();
                assertNotEquals(SubscriberFactory.class, factoryType.getMethod("removeSubscriber", ProjectSubscriptionName.class).getDeclaringClass(),
                    "the proxy declares the removal, which it forwards to the default of the factory, which removes nothing");
            }
            send(harness.context(), "one");
            awaitTrue("the listener receives", () -> received(harness.context()).contains("first one"));
            Object listener = listener(harness.context());

            changedInPlace(harness, "example.Listener");

            // recreating the listener would leave the subscriber the factory cannot remove delivering to the old one
            assertEquals(1, harness.generation(), "the application did not restart");
            assertSame(listener, listener(harness.context()), "the listener is kept, with its subscriber");
            send(harness.context(), "two");
            awaitTrue("the kept listener receives", () -> received(harness.context()).contains("first two"));
            assertEquals(1, created(harness.context()), "the factory created one subscriber, which is kept: no second one competes for the messages");
            assertEquals(List.of("first one", "first two"), received(harness.context()), "the subscriber received each message once");
        }
    }

    /**
     * How many subscribers the subscriber factory of the application created.
     */
    private static int created(ApplicationContext context) throws ReflectiveOperationException {
        return ((AtomicInteger) type(context, "example.CreatingSubscriberFactory").getField("CREATED").get(null)).get();
    }

    @Test
    void aSubscriberFactoryThatAddedNoSubscriberDoesNotKeepTheSerializers() throws Exception {
        PubSubEmulator.Names names = emulator.create("publisher-only");
        try (ReloadHarness harness = ReloadHarness.inDirectory(project)) {
            properties(harness);
            harness.source("example.SerDesFactory", SERDES_FACTORY);
            harness.source("example.TaggedClient", TAGGED_CLIENT.formatted(names.topic()));
            harness.source("example.CreatingSubscriberFactory", CREATING_SUBSCRIBER_FACTORY.formatted(""));
            harness.start();
            sendTagged(harness.context(), "one");
            assertEquals("built 1: data", serializeTagged(harness.context(), "data"));

            // no listener: the factory that cannot remove a subscriber added none, so none is left behind
            changedInPlace(harness, "example.SerDesFactory");

            assertEquals(1, harness.generation(), "the application did not restart");
            assertEquals("built 2: data", serializeTagged(harness.context(), "data"), "the registry holds what the factory built again");
            sendTagged(harness.context(), "two");
        }
    }

    private static Map<String, String> configuration() {
        return Map.of(
            "gcp.project-id", PubSubEmulator.PROJECT,
            "pubsub.emulator.host", emulator.host()
        );
    }

    private static void properties(ReloadHarness harness) {
        configuration().forEach(harness::property);
    }

    /**
     * The executor service an instrumented one runs on.
     */
    private static ExecutorService unwrap(ExecutorService executorService) throws Exception {
        for (Class<?> type = executorService.getClass(); type != null; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getName().equals("getTarget") && method.getParameterCount() == 0) {
                    return unwrap((ExecutorService) method.invoke(executorService));
                }
            }
        }
        return executorService;
    }

    private static ManagedChannel channel(TransportChannelProvider channelProvider) throws Exception {
        return (ManagedChannel) ((GrpcTransportChannel) ((FixedTransportChannelProvider) channelProvider).getTransportChannel()).getChannel();
    }

    private static void send(ApplicationContext context, String message) throws Exception {
        Class<?> clientType = type(context, "example.Client");
        Object client = context.getBean(clientType);
        clientType.getMethod("send", byte[].class).invoke(client, (Object) message.getBytes(StandardCharsets.UTF_8));
    }

    private static String serializeTagged(ApplicationContext context, String data) {
        PubSubMessageSerDes serDes = context.getBean(PubSubMessageSerDesRegistry.class).find("application/x-tagged").orElseThrow();
        return new String(serDes.serialize(data), StandardCharsets.UTF_8);
    }

    private static void sendTagged(ApplicationContext context, String message) throws Exception {
        Class<?> clientType = type(context, "example.TaggedClient");
        clientType.getMethod("send", String.class).invoke(context.getBean(clientType), message);
    }

    /**
     * The subscriber the default subscriber factory holds for a subscription.
     */
    @SuppressWarnings("unchecked")
    private static Subscriber subscriber(ApplicationContext context, String subscription) throws Exception {
        DefaultSubscriberFactory factory = context.getBean(DefaultSubscriberFactory.class);
        Field subscribers = DefaultSubscriberFactory.class.getDeclaredField("subscribers");
        subscribers.setAccessible(true);
        Subscriber subscriber = ((Map<?, Subscriber>) subscribers.get(factory)).get(ProjectSubscriptionName.of(PubSubEmulator.PROJECT, subscription));
        assertNotNull(subscriber, "a subscriber of " + subscription);
        return subscriber;
    }

    @SuppressWarnings("unchecked")
    private static List<PublisherInterface> publishers(Object retainedPublishers) throws Exception {
        Method publishers = retainedPublishers.getClass().getDeclaredMethod("publishers");
        publishers.setAccessible(true);
        return new ArrayList<>((Collection<PublisherInterface>) publishers.invoke(retainedPublishers));
    }

    private static void awaitTrue(String what, BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Timed out waiting until " + what);
            }
            Thread.sleep(50);
        }
    }

    /**
     * Tells the running generation that a class was redefined in place, as the development runtime does after it
     * redefined the class. The context is not kept: a reference to it would keep the generation reachable.
     */
    private static void changedInPlace(ReloadHarness harness, String className) {
        ApplicationContext context = harness.context();
        context.publishEvent(new ClassChangeEvent(PubSubReloadTest.class, Set.of(), context.getClassLoader(),
            List.of(new ClassChange(className, ClassChange.Kind.MODIFIED)), ReloadStrategy.RELOAD));
    }

    private static void assertReloaderPresent(ApplicationContext context) {
        // the bean that follows the changes exists in development mode only
        String reloader = "io.micronaut.gcp.pubsub.intercept.DevelopmentPubSubReloader";
        assertTrue(context.containsBean(type(context, reloader)), reloader);
    }

    private static Object listener(ApplicationContext context) {
        return context.getBean(type(context, "example.Listener"));
    }

    private static List<String> received(ApplicationContext context) {
        return received(listener(context));
    }

    @SuppressWarnings("unchecked")
    private static List<String> received(Object bean) {
        try {
            return (List<String>) bean.getClass().getMethod("received").invoke(bean);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot read what " + bean + " received", e);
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
