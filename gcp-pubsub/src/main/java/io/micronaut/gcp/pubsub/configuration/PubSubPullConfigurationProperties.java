/*
 * Copyright 2017-2027 original authors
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
package io.micronaut.gcp.pubsub.configuration;

import io.micronaut.context.annotation.ConfigurationProperties;
import io.micronaut.core.util.Toggleable;

/**
 * Configuration properties for pull subscriptions.
 *
 * @since 6.3.0
 */
@ConfigurationProperties(PubSubPullConfigurationProperties.PREFIX)
public class PubSubPullConfigurationProperties implements Toggleable {

    public static final String PREFIX = PubSubConfigurationProperties.PREFIX + ".pull";

    /**
     * The default enable value.
     */
    public static final boolean DEFAULT_ENABLED = true;

    private boolean enabled = DEFAULT_ENABLED;

    /**
     * Whether pull subscriptions are enabled.
     *
     * @return whether methods annotated with {@link io.micronaut.gcp.pubsub.annotation.Subscription} receive messages
     */
    @Override
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Enables pull subscriptions. Publishers and push subscriptions do not depend on this. Default value {@value #DEFAULT_ENABLED}
     *
     * @param enabled {@code true} if they should be enabled
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
