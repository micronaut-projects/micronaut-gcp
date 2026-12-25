package io.micronaut.gcp.pubsub;

import com.google.cloud.pubsub.v1.AckReplyConsumer;
import com.google.cloud.pubsub.v1.MessageReceiver;
import com.google.pubsub.v1.ProjectSubscriptionName;
import com.google.pubsub.v1.ProjectTopicName;
import com.google.pubsub.v1.PubsubMessage;
import io.micronaut.gcp.GoogleCloudConfiguration;
import io.micronaut.gcp.pubsub.bind.SubscriberFactoryConfig;
import io.micronaut.gcp.pubsub.support.PublisherFactoryConfig;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * An in-memory replacement for the Pub/Sub broker. It delivers a message published to a topic to the subscriber of
 * the subscription with the same name in the same project, on a thread of its own as the Google client does.
 */
@Singleton
public class MockPubSubEngine {

    public static final String ACK = "ack";
    public static final String NACK = "nack";
    public static final String MESSAGE_ID = "1234";

    private final Map<String, SubscriberFactoryConfig> subscribers = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<String>> replies = new ConcurrentHashMap<>();
    private final List<Published> published = new CopyOnWriteArrayList<>();
    private final ExecutorService deliveries = Executors.newSingleThreadExecutor();
    private final GoogleCloudConfiguration configuration;

    MockPubSubEngine(GoogleCloudConfiguration configuration) {
        this.configuration = configuration;
    }

    /**
     * @return The messages published since the last call of {@link #clear()}
     */
    public List<Published> published() {
        return published;
    }

    /**
     * @param subscription The simple name of a subscription of the default project
     * @return How the subscriber answers the first message it receives after the last call of {@link #clear()}. Fails
     *     if there is no answer within 10 seconds.
     */
    public CompletableFuture<String> reply(String subscription) {
        return reply(configuration.getProjectId(), subscription);
    }

    /**
     * @param project      The name of a project
     * @param subscription The simple name of a subscription of that project
     * @return As {@link #reply(String)}
     */
    public CompletableFuture<String> reply(String project, String subscription) {
        return replyOf(ProjectSubscriptionName.of(project, subscription)).copy().orTimeout(10, TimeUnit.SECONDS);
    }

    /**
     * Forgets the published messages and the replies.
     */
    public void clear() {
        published.clear();
        replies.clear();
    }

    /**
     * @param subscription The simple name of a subscription of the default project
     * @return The configuration of its subscriber
     */
    public SubscriberFactoryConfig subscriber(String subscription) {
        return subscribers.get(ProjectSubscriptionName.of(configuration.getProjectId(), subscription).toString());
    }

    void register(SubscriberFactoryConfig config) {
        subscribers.put(config.getSubscriptionName().toString(), config);
    }

    void publish(PublisherFactoryConfig config, PubsubMessage message) {
        published.add(new Published(config, message));
        ProjectTopicName topic = config.getTopicState().getProjectTopicName();
        ProjectSubscriptionName subscription = ProjectSubscriptionName.of(topic.getProject(), topic.getTopic());
        SubscriberFactoryConfig subscriber = subscribers.get(subscription.toString());
        if (subscriber != null) {
            MessageReceiver receiver = subscriber.getReceiver();
            PubsubMessage delivered = message.toBuilder().setMessageId(MESSAGE_ID).build();
            deliveries.execute(() -> receiver.receiveMessage(delivered, new AckReplyConsumer() {
                @Override
                public void ack() {
                    replyOf(subscription).complete(ACK);
                }

                @Override
                public void nack() {
                    replyOf(subscription).complete(NACK);
                }
            }));
        }
    }

    private CompletableFuture<String> replyOf(ProjectSubscriptionName subscription) {
        return replies.computeIfAbsent(subscription.toString(), name -> new CompletableFuture<>());
    }

    @PreDestroy
    void close() {
        deliveries.shutdownNow();
    }

    /**
     * A published message.
     *
     * @param config  The configuration of its publisher
     * @param message The message
     */
    public record Published(PublisherFactoryConfig config, PubsubMessage message) {

        /**
         * @return The full name of the topic
         */
        public String topic() {
            return config.getTopicState().getProjectTopicName().toString();
        }
    }
}
