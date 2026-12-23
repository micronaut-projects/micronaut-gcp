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
package io.micronaut.gcp.pubsub.support;

import io.micronaut.context.env.DevelopmentActive;
import io.micronaut.core.annotation.Internal;
import jakarta.inject.Singleton;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Creates what development mode retains across a restart on a thread of its own, whose stack holds no class of the
 * application. A gRPC channel keeps the stack trace of where it was built, and a class of the Pub/Sub client an
 * exception created as it is initialized: built on a stack of the application, they would keep the generation that
 * built them reachable for as long as they live. The thread also gives the threads they start the loader of the
 * Pub/Sub client as their context class loader, rather than that of the generation, and inherits no
 * {@link InheritableThreadLocal} value of the caller, which the threads it starts would inherit in turn and hold for
 * as long as they live.
 *
 * <p>It exists only in development mode, and holds nothing: its presence tells that development mode is on. Outside
 * development mode, what it would build is built on the calling thread, as before.</p>
 *
 * @author graemerocher
 * @since 6.3.0
 */
@Internal
@Singleton
@DevelopmentActive
public final class DevelopmentThreads {

    /**
     * Calls a supplier on a thread of its own, and waits for it.
     *
     * @param what What is built, for the name of the thread
     * @param supplier What builds it
     * @param <T> The type built
     * @return What the supplier returned
     */
    public <T> T outsideTheApplication(String what, Supplier<T> supplier) {
        // what the supplier threw, as it threw it: the future wraps it, unless it is a CompletionException already
        AtomicReference<RuntimeException> runtimeFailure = new AtomicReference<>();
        AtomicReference<Error> errorFailure = new AtomicReference<>();
        Supplier<T> build = () -> {
            try {
                return supplier.get();
            } catch (RuntimeException e) {
                runtimeFailure.set(e);
                throw e;
            } catch (Error e) {
                errorFailure.set(e);
                throw e;
            }
        };
        CompletableFuture<T> result = CompletableFuture.supplyAsync(build, task -> {
            // inherits no thread local of the caller: a value may belong to the generation that calls
            Thread thread = new Thread(null, task, "pubsub-dev-" + what, 0, false);
            thread.setContextClassLoader(DevelopmentThreads.class.getClassLoader());
            thread.setDaemon(true);
            thread.start();
        });
        try {
            // waits without being interrupted, and keeps the interrupt status of the caller for it to handle
            return result.join();
        } catch (CompletionException e) {
            if (runtimeFailure.get() != null) {
                throw runtimeFailure.get();
            }
            if (errorFailure.get() != null) {
                throw errorFailure.get();
            }
            // a checked exception the supplier threw without declaring it
            throw new IllegalStateException(e.getCause());
        }
    }

    /**
     * Initializes a class on a thread of its own.
     *
     * @param className The class
     * @param loader The loader of the class
     */
    public void initialize(String className, ClassLoader loader) {
        outsideTheApplication("init", () -> {
            try {
                return Class.forName(className, true, loader);
            } catch (ClassNotFoundException | LinkageError _) {
                // not there in this version of the client: nothing to initialize
                return null;
            }
        });
    }
}
