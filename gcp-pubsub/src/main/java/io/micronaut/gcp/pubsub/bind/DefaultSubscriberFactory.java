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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.PreDestroy;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;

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

    public DefaultSubscriberFactory(@Named(Modules.PUBSUB) TransportChannelProvider transportChannelProvider,
                                    @Named(Modules.PUBSUB) CredentialsProvider credentialsProvider,
                                    BeanContext beanContext) {
        this.transportChannelProvider = transportChannelProvider;
        this.credentialsProvider = credentialsProvider;
        this.beanContext = beanContext;
    }

    @Override
    public Subscriber createSubscriber(SubscriberFactoryConfig config) {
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
        subscriber.startAsync();
        return subscriber;
    }

    /**
     * Stops the subscriber of a subscription and forgets it, waiting until it has terminated: the messages it received
     * are processed, or nacked when {@code gcp.pubsub.nack-on-shutdown} is set, before it returns.
     *
     * @param subscriptionName The subscription
     * @since 6.3.0
     */
    @Override
    public void removeSubscriber(ProjectSubscriptionName subscriptionName) {
        Subscriber subscriber = subscribers.remove(subscriptionName);
        if (subscriber == null) {
            return;
        }
        try {
            // one still starting is stopped too: it would otherwise become active alongside its replacement
            ApiService.State state = subscriber.state();
            if (state != ApiService.State.TERMINATED && state != ApiService.State.FAILED) {
                subscriber.stopAsync().awaitTerminated();
            }
        } catch (Exception e) {
            logger.error("Failed stopping subscriber for " + subscriptionName, e);
        }
        logger.debug("Subscriber for {} was removed.", subscriptionName);
    }

    /**
     * {@code true} for this class only: a subclass may create its subscribers in a way of its own, which
     * {@link #removeSubscriber(ProjectSubscriptionName)} would not find, and declares that it removes them by
     * overriding this method.
     *
     * @return Whether the subscribers are removed
     * @since 6.3.0
     */
    @Override
    public boolean supportsSubscriberRemoval() {
        return getClass() == DefaultSubscriberFactory.class;
    }

    @PreDestroy
    @Override
    public void close() throws Exception {
        while (!subscribers.entrySet().isEmpty()) {
            Iterator<Map.Entry<ProjectSubscriptionName, Subscriber>> it = subscribers.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<ProjectSubscriptionName, Subscriber> entry = it.next();
                SubscriberInterface subscriber = entry.getValue();
                try {
                    if (subscriber.isRunning()) {
                        subscriber.stopAsync().awaitTerminated();
                    } else {
                        logger.warn("Subscriber for {} was terminated early.", entry.getKey());
                        if (subscriber.state() == ApiService.State.FAILED && logger.isTraceEnabled()) {
                            logger.trace("Subscriber {} failed due to ", entry.getKey(), subscriber.failureCause());
                        }
                    }
                } catch (Exception e) {
                    logger.error("Failed stopping subscriber for " + entry.getKey(), e);
                } finally {
                    it.remove();
                    logger.debug("Subscriber for {} was shut down successfully.", entry.getKey());
                }
            }
        }
    }

    final boolean isRunning(ProjectSubscriptionName subscriptionName) {
        if (subscribers.containsKey(subscriptionName)) {
            return subscribers.get(subscriptionName).isRunning();
        }
        return false;
    }
}
