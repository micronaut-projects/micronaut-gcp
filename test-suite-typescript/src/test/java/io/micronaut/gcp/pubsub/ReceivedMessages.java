package io.micronaut.gcp.pubsub;

import jakarta.inject.Singleton;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * What the subscribers received. A Java class, so that all event loops share it.
 */
@Singleton
public class ReceivedMessages {

    private final List<String> messages = new CopyOnWriteArrayList<>();

    /**
     * @param message A received message
     */
    public void add(String message) {
        messages.add(message);
    }

    /**
     * @return The received messages
     */
    public List<String> all() {
        return messages;
    }

    /**
     * Forgets the messages.
     */
    public void clear() {
        messages.clear();
    }
}
