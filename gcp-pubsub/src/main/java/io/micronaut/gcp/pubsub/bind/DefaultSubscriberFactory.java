/*
 * Copyright 2017-2020 original authors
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
package io.micronaut.gcp.pubsub.bind;

import com.google.api.core.ApiService;
import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.core.FixedExecutorProvider;
import com.google.api.gax.rpc.TransportChannelProvider;
import com.google.cloud.pubsub.v1.Subscriber;
import com.google.cloud.pubsub.v1.SubscriberInterface;
import com.google.pubsub.v1.ProjectSubscriptionName;
import io.micronaut.context.BeanContext;
import io.micronaut.gcp.Modules;
import io.micronaut.gcp.pubsub.configuration.SubscriberConfigurationProperties;
import io.micronaut.gcp.pubsub.exception.PubSubListenerException;
import io.micronaut.inject.qualifiers.Qualifiers;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Default implementation of {@link SubscriberFactory}.
 * @author Vinicius Carvalho
 * @since 2.0.0
 */
@Singleton
public class DefaultSubscriberFactory implements SubscriberFactory, AutoCloseable {

    private final ConcurrentHashMap<ProjectSubscriptionName, Subscriber> subscribers = new ConcurrentHashMap<>();
    private final TransportChannelProvider transportChannelProvider;
    private final CredentialsProvider credentialsProvider;
    private final BeanContext beanContext;
    private final Logger logger = LoggerFactory.getLogger(DefaultSubscriberFactory.class);
    private final Object lifecycleLock = new Object();
    private boolean shutdown;

    public DefaultSubscriberFactory(@Named(Modules.PUBSUB) TransportChannelProvider transportChannelProvider,
                                    @Named(Modules.PUBSUB) CredentialsProvider credentialsProvider,
                                    BeanContext beanContext) {
        this.transportChannelProvider = transportChannelProvider;
        this.credentialsProvider = credentialsProvider;
        this.beanContext = beanContext;
    }

    @Override
    public Subscriber createSubscriber(SubscriberFactoryConfig config) {
        synchronized (lifecycleLock) {
            checkNotShutdown();
        }
        Subscriber subscriber = subscribers.compute(config.getSubscriptionName(), (k, v) -> {
            if (v == null) {
                Subscriber.Builder builder = Subscriber.newBuilder(config.getSubscriptionName(), config.getReceiver())
                        .setChannelProvider(this.transportChannelProvider)
                        .setCredentialsProvider(this.credentialsProvider);

                Optional<SubscriberConfigurationProperties> subscriberConfiguration = beanContext.findBean(SubscriberConfigurationProperties.class, Qualifiers.byName(config.getSubscriberConfiguration()));
                String executor = subscriberConfiguration.map(s -> s.getExecutor()).orElse(config.getDefaultExecutor());
                ExecutorService executorService = beanContext.getBean(ExecutorService.class, Qualifiers.byName(executor));
                if (!(executorService instanceof ScheduledExecutorService)) {
                    throw new IllegalStateException("Invalid Executor type provided, please make sure you have a ScheduledExecutorService configured for Subscriber: "  + config.getSubscriptionName().getSubscription());
                }
                builder.setExecutorProvider(FixedExecutorProvider.create((ScheduledExecutorService) executorService));
                if (subscriberConfiguration.isPresent()) {
                    SubscriberConfigurationProperties properties = subscriberConfiguration.get();
                    builder.setMaxAckExtensionPeriod(properties.getMaxAckExtensionPeriod());
                    builder.setParallelPullCount(properties.getParallelPullCount());
                    builder.setMaxDurationPerAckExtension(properties.getMaxDurationPerAckExtension());
                    builder.setFlowControlSettings(properties.getFlowControlSettings().build());
                }
                return builder.build();
            }
            throw new PubSubListenerException(String.format("Subscription %s is already registered for another" +
                    " method", config.getSubscriptionName().toString()));
        });
        synchronized (lifecycleLock) {
            // the shutdown may have begun since the first check: it then finds the subscriber registered, or it is
            // removed here, but it never starts
            if (shutdown) {
                subscribers.remove(config.getSubscriptionName(), subscriber);
            }
            checkNotShutdown();
            subscriber.startAsync();
        }
        return subscriber;
    }

    @PreDestroy
    @Override
    public void close() throws Exception {
        stopSubscribers(null);
    }

    /**
     * Stops all subscribers and waits until they have drained. Only the first call has an effect.
     *
     * @param timeout How long to wait in total, or {@code null} to wait until all of them have stopped
     * @return The subscribers that are still stopping after the timeout
     */
    final List<Subscriber> stopSubscribers(@Nullable Duration timeout) {
        synchronized (lifecycleLock) {
            if (shutdown) {
                return List.of();
            }
            shutdown = true;
        }
        long start = System.nanoTime();
        Map<ProjectSubscriptionName, Subscriber> stopping = new LinkedHashMap<>();
        // stop all of them first, so that they drain at the same time
        subscribers.forEach((name, subscriber) -> {
            if (hasEnded(subscriber)) {
                logger.warn("Subscriber for {} was terminated early.", name);
                if (subscriber.state() == ApiService.State.FAILED && logger.isTraceEnabled()) {
                    logger.trace("Subscriber {} failed due to ", name, subscriber.failureCause());
                }
                subscribers.remove(name);
            } else {
                try {
                    // also one that is still starting, which would otherwise run on after the shutdown
                    subscriber.stopAsync();
                    stopping.put(name, subscriber);
                } catch (RuntimeException e) {
                    subscribers.remove(name);
                    logger.error("Failed stopping subscriber for {}", name, e);
                }
            }
        });
        List<Subscriber> unfinished = new ArrayList<>();
        stopping.forEach((name, subscriber) -> {
            try {
                if (timeout == null) {
                    subscriber.awaitTerminated();
                } else {
                    long remaining = timeout.toNanos() - (System.nanoTime() - start);
                    subscriber.awaitTerminated(Math.max(0, remaining), TimeUnit.NANOSECONDS);
                }
                subscribers.remove(name);
                logger.debug("Subscriber for {} was shut down successfully.", name);
            } catch (TimeoutException e) {
                logger.warn("Subscriber for {} did not stop within the grace period.", name);
                unfinished.add(subscriber);
            } catch (Exception e) {
                subscribers.remove(name);
                logger.error("Failed stopping subscriber for {}", name, e);
            }
        });
        return unfinished;
    }

    /**
     * @return The number of subscribers that have not stopped yet
     */
    final long activeSubscribers() {
        return subscribers.values().stream().filter(subscriber -> !hasEnded(subscriber)).count();
    }

    private void checkNotShutdown() {
        if (shutdown) {
            throw new PubSubListenerException("Cannot create subscriber after shutdown has been initiated");
        }
    }

    static boolean hasEnded(SubscriberInterface subscriber) {
        ApiService.State state = subscriber.state();
        return state == ApiService.State.TERMINATED || state == ApiService.State.FAILED;
    }

    final boolean isRunning(ProjectSubscriptionName subscriptionName) {
        if (subscribers.containsKey(subscriptionName)) {
            return subscribers.get(subscriptionName).isRunning();
        }
        return false;
    }
}
