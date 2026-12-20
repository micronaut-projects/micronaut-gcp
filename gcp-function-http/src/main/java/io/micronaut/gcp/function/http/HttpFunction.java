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
package io.micronaut.gcp.function.http;

import com.google.cloud.functions.HttpRequest;
import com.google.cloud.functions.HttpResponse;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.ApplicationContextBuilder;
import io.micronaut.context.env.Environment;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import io.micronaut.core.convert.ConversionService;
import io.micronaut.core.type.Argument;
import io.micronaut.core.util.StringUtils;
import io.micronaut.function.executor.FunctionInitializer;
import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpMethod;
import io.micronaut.http.HttpRequestFactory;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.body.MessageBodyHandlerRegistry;
import io.micronaut.http.body.MessageBodyWriter;
import io.micronaut.http.codec.CodecException;
import io.micronaut.http.cookie.ClientCookieEncoder;
import io.micronaut.inject.qualifiers.Qualifiers;
import io.micronaut.json.JsonMapper;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.servlet.http.BodyBuilder;
import io.micronaut.servlet.http.DefaultServletExchange;
import io.micronaut.servlet.http.ServletExchange;
import io.micronaut.servlet.http.ServletHttpHandler;
import io.micronaut.http.simple.SimpleHttpHeaders;
import io.netty.util.internal.MacAddressUtil;
import io.netty.util.internal.PlatformDependent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;

/**
 * Entry point into the Micronaut + GCP integration.
 *
 * @author graemerocher
 * @since 1.2.0
 */
public class HttpFunction extends FunctionInitializer implements com.google.cloud.functions.HttpFunction {

    static {
        byte[] bestMacAddr = new byte[8];
        PlatformDependent.threadLocalRandom().nextBytes(bestMacAddr);
        System.setProperty("io.netty.machineId", MacAddressUtil.formatAddress(bestMacAddr));
    }

    protected static final Logger LOG = LoggerFactory.getLogger(HttpFunction.class);

    private final ServletHttpHandler<HttpRequest, HttpResponse> httpHandler;

    private final ConversionService conversionService;
    private final BodyBuilder bodyBuilder;
    private final Executor executor;
    private final MessageBodyHandlerRegistry messageBodyHandlerRegistry;
    // no initializer: the default constructor of the superclass sets it, through buildApplicationContext
    private @Nullable Thread shutdownHook;

    /**
     * Default constructor.
     */
    public HttpFunction() {
        httpHandler = initializeHandler();
        this.conversionService = applicationContext.getBean(ConversionService.class);
        this.bodyBuilder = applicationContext.getBean(BodyBuilder.class);
        this.executor = applicationContext.getBean(Executor.class, Qualifiers.byName(TaskExecutors.BLOCKING));
        this.messageBodyHandlerRegistry = applicationContext.getBean(MessageBodyHandlerRegistry.class);
    }

    public HttpFunction(ApplicationContext context) {
        super(context);
        httpHandler = initializeHandler();
        this.conversionService = applicationContext.getBean(ConversionService.class);
        this.bodyBuilder = applicationContext.getBean(BodyBuilder.class);
        this.executor = applicationContext.getBean(Executor.class, Qualifiers.byName(TaskExecutors.BLOCKING));
        this.messageBodyHandlerRegistry = applicationContext.getBean(MessageBodyHandlerRegistry.class);
    }

    private ServletHttpHandler<HttpRequest, HttpResponse> initializeHandler() {
        final ServletHttpHandler<HttpRequest, HttpResponse> httpHandler = new ServletHttpHandler<HttpRequest, HttpResponse>(applicationContext, conversionService) {
            @Override
            protected ServletExchange<HttpRequest, HttpResponse> createExchange(HttpRequest request, HttpResponse response) {
                final GoogleFunctionHttpResponse<Object> res =
                        new GoogleFunctionHttpResponse<>(response, conversionService);
                final GoogleFunctionHttpRequest<Object> req =
                        new GoogleFunctionHttpRequest<>(request, res, conversionService, bodyBuilder, executor);

                return new DefaultServletExchange<>(req, res);
            }

            @Override
            public void service(HttpRequest request, HttpResponse response) {
                ServletExchange<HttpRequest, HttpResponse> exchange = createExchange(request, response);
                service(exchange);
            }
        };

        registerShutdownHook();
        return httpHandler;
    }

    /**
     * Registers the shutdown hook that closes the application context, unless it is registered already. One hook, which
     * {@link #close()} removes: as the context is built, so that a context whose startup fails is closed too, or as the
     * handler is created for a context given to the function.
     */
    private void registerShutdownHook() {
        if (shutdownHook == null) {
            Thread hook = new Thread(this::closeContextOnShutdown);
            Runtime.getRuntime().addShutdownHook(hook);
            shutdownHook = hook;
        }
    }

    private void closeContextOnShutdown() {
        ApplicationContext context = applicationContext;
        if (context != null && context.isRunning()) {
            context.close();
        }
    }

    /**
     * Closes the function and removes the shutdown hook it registered, which would otherwise keep the
     * closed application context reachable until the JVM exits.
     */
    @Override
    public void close() {
        Thread hook = shutdownHook;
        if (hook != null) {
            shutdownHook = null;
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException _) {
                // the JVM is shutting down: the hook runs anyway
            }
        }
        super.close();
    }

    /**
     * Builds the application context as the superclass does, but with the shutdown hook of this function rather than
     * the one the superclass registers there, which nothing removes and which would keep this function and its closed
     * context reachable until the JVM exits. {@link #close()} removes the hook of this function.
     *
     * @param context Unused
     * @return The application context
     */
    @Override
    protected ApplicationContext buildApplicationContext(@Nullable Object context) {
        if (applicationContext == null) {
            ApplicationContextBuilder builder = newApplicationContextBuilder();
            Package pkg = getClass().getPackage();
            if (pkg != null && StringUtils.isNotEmpty(pkg.getName())) {
                builder.packages(pkg.getName());
            }
            applicationContext = builder.build();
            registerShutdownHook();
        }
        return applicationContext;
    }

    @Override
    protected void startThis(ApplicationContext applicationContext) {
        final long time = System.currentTimeMillis();
        try {
            super.startThis(applicationContext);
        } finally {
            if (LOG.isInfoEnabled()) {
                LOG.info("Initialized function in: {}ms", (System.currentTimeMillis() - time));
            }
        }
    }

    @NonNull
    @Override
    protected ApplicationContextBuilder newApplicationContextBuilder() {
        final ApplicationContextBuilder builder = super.newApplicationContextBuilder();
        builder.deduceEnvironment(false);
        builder.environments(Environment.FUNCTION, Environment.GOOGLE_COMPUTE);
        return builder;
    }

    @Override
    public void service(HttpRequest request, HttpResponse response) throws Exception {
        httpHandler.service(request, response);
    }

    /**
     * Invoke the function directly with the given request object.
     * @param request The request object
     * @return The response object
     */
    public GoogleHttpResponse invoke(HttpRequest request) {
        HttpResponseImpl response = new HttpResponseImpl(conversionService);
        httpHandler.service(Objects.requireNonNull(request), response);
        return response;
    }

    /**
     * Invoke the function directly with the given request object.
     * @param method The method
     * @param uri The URI
     * @return The response object
     */
    public GoogleHttpResponse invoke(HttpMethod method, String uri) {
        MutableHttpRequest<Object> request = HttpRequestFactory.INSTANCE.create(method, uri);
        HttpResponseImpl response = new HttpResponseImpl(conversionService);
        httpHandler.service(toGoogleRequest(request, applicationContext.getBean(JsonMapper.class)), response);
        return response;
    }

    /**
     * Invoke the function directly with the given request object.
     * @param method The method
     * @param uri The URI
     * @param body The body
     * @return The response object
     */
    public GoogleHttpResponse invoke(HttpMethod method, String uri, Object body) {
        MutableHttpRequest<Object> request = HttpRequestFactory.INSTANCE.create(method, uri);
        request.body(body);
        HttpResponseImpl response = new HttpResponseImpl(conversionService);
        httpHandler.service(toGoogleRequest(request, applicationContext.getBean(JsonMapper.class)), response);
        return response;
    }

    /**
     * Invoke the function directly with the given request object.
     * @param request The request object
     * @return The response object
     */
    public GoogleHttpResponse invoke(io.micronaut.http.HttpRequest<?> request) {
        HttpResponseImpl response = new HttpResponseImpl(conversionService);
        httpHandler.service(toGoogleRequest(Objects.requireNonNull(request), applicationContext.getBean(JsonMapper.class)), response);
        return response;
    }

    private HttpRequest toGoogleRequest(io.micronaut.http.HttpRequest<?> request, JsonMapper jsonMapper) {
        Map<String, List<String>> headers = new LinkedHashMap<>();
        Map<String, List<String>> parameters = new LinkedHashMap<>();
        request.getHeaders().forEach(headers::put);
        request.getParameters().forEach(parameters::put);
        Object body = request.getBody().orElse(null);
        byte[] bodyBytes = bodyToByteArray(body, request, jsonMapper);
        if (body != null && !headers.containsKey(HttpHeaders.CONTENT_LENGTH)) {
            headers.put(HttpHeaders.CONTENT_LENGTH, List.of(String.valueOf(bodyBytes.length)));
        }
        try {
            request.getCookies().forEach((s, cookie) ->
                    headers.computeIfAbsent(HttpHeaders.COOKIE, s1 -> new ArrayList<>())
                            .add(ClientCookieEncoder.INSTANCE.encode(cookie)));
        } catch (UnsupportedOperationException e) {
            //not all request types support retrieving cookies
        }
        return new HttpRequest() {
            @Override
            public String getMethod() {
                return request.getMethodName();
            }

            @Override
            public String getUri() {
                return request.getUri().toString();
            }

            @Override
            public String getPath() {
                return request.getPath();
            }

            @Override
            public Optional<String> getQuery() {
                return Optional.of(request.getUri().getQuery());
            }

            @Override
            public Map<String, List<String>> getQueryParameters() {
                return parameters;
            }

            @Override
            public Map<String, HttpPart> getParts() {
                return GoogleMultipartParts.fromBody(body).orElse(Collections.emptyMap());
            }

            @Override
            public Optional<String> getContentType() {
                List<String> values = headers.get(HttpHeaders.CONTENT_TYPE);
                if (values != null) {
                    Iterator<String> i = values.iterator();
                    if (i.hasNext()) {
                        return Optional.ofNullable(i.next());
                    }
                }
                return Optional.empty();
            }

            @Override
            public long getContentLength() {
                List<String> values = headers.get(HttpHeaders.CONTENT_LENGTH);
                if (values != null) {
                    Iterator<String> i = values.iterator();
                    if (i.hasNext()) {
                        return Long.parseLong(i.next());
                    }
                }
                return 0;
            }

            @Override
            public Optional<String> getCharacterEncoding() {
                List<String> values = headers.get(HttpHeaders.CONTENT_ENCODING);
                if (values != null) {
                    Iterator<String> i = values.iterator();
                    if (i.hasNext()) {
                        return Optional.ofNullable(i.next());
                    }
                }
                return Optional.empty();
            }

            @Override
            public InputStream getInputStream() {
                return new ByteArrayInputStream(bodyBytes);
            }

            @Override
            public BufferedReader getReader() {
                return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
            }

            @Override
            public Map<String, List<String>> getHeaders() {
                return headers;
            }
        };
    }

    private byte[] bodyToByteArray(Object body, io.micronaut.http.HttpRequest<?> request, JsonMapper jsonMapper) {
        if (body == null) {
            return new byte[0];
        }
        if (body instanceof CharSequence csBody) {
            return csBody.toString().getBytes();
        }
        if (body instanceof byte[] byteBody) {
            return byteBody;
        }

        MediaType mediaType = request.getContentType().orElse(null);
        if (mediaType != null) {
            @SuppressWarnings("unchecked")
            Argument<Object> bodyArgument = (Argument<Object>) Argument.of(body.getClass());
            @SuppressWarnings("unchecked")
            MessageBodyWriter<Object> writer = (MessageBodyWriter<Object>) messageBodyHandlerRegistry
                .findWriter(bodyArgument, mediaType)
                .orElseGet(() -> messageBodyHandlerRegistry.findWriter(bodyArgument).orElse(null));
            if (writer != null) {
                try {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    writer.writeTo(bodyArgument, mediaType, body, new SimpleHttpHeaders(conversionService), baos);
                    return baos.toByteArray();
                } catch (CodecException e) {
                    if (LOG.isDebugEnabled()) {
                        LOG.debug("Failed to encode body using MessageBodyWriter for media type {}", mediaType, e);
                    }
                }
            }
            return new byte[0];
        }

        // No mediatype, so try and convert the body to a byte array from whatever it may be
        return BodyUtils.bodyAsByteArray(
                jsonMapper,
                () -> request.getContentType().orElse(null),
                request::getCharacterEncoding,
                () -> body
            )
            .orElseGet(() -> new byte[0]);
    }

    /**
     * Implementation of {@link GoogleHttpResponse}.
     */
    private static final class HttpResponseImpl implements GoogleHttpResponse {

        private int statusCode = HttpStatus.OK.getCode();
        private ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        private Map<String, List<String>> headers = new LinkedHashMap<>();
        private String message;

        private final ConversionService conversionService;

        private HttpResponseImpl(ConversionService conversionService) {
            this.conversionService = conversionService;
        }

        @Override
        public void setStatusCode(int code) {
            this.statusCode = code;
        }

        @Override
        public int getStatusCode() {
            return statusCode;
        }

        @Override
        public HttpHeaders getHttpHeaders() {
            return new GoogleFunctionHeaders(conversionService);
        }

        @Override
        public String getBodyAsText() {
            return outputStream.toString(StandardCharsets.UTF_8);
        }

        @Override
        public byte[] getBodyAsBytes() {
            return outputStream.toByteArray();
        }

        @Override
        public <T> Optional<T> getBody(Argument<T> type) {
            return conversionService.convert(
                    outputStream.toByteArray(),
                    Objects.requireNonNull(type, "Type cannot be null")
            );
        }

        @Override
        public String getMessage() {
            return message;
        }

        @Override
        public void setStatusCode(int code, String message) {
            this.statusCode = code;
            this.message = message;
        }

        @Override
        public void setContentType(String contentType) {
            ArrayList<String> value = new ArrayList<>();
            value.add(contentType);
            headers.put(HttpHeaders.CONTENT_TYPE, value);
        }

        @Override
        public Optional<String> getContentType() {
            List<String> values = headers.get(HttpHeaders.CONTENT_TYPE);
            if (values != null) {
                Iterator<String> i = values.iterator();
                if (i.hasNext()) {
                    return Optional.ofNullable(i.next());
                }
            }
            return Optional.empty();
        }

        @Override
        public void appendHeader(String header, String value) {
            headers.computeIfAbsent(header, s -> new ArrayList<>()).add(value);
        }

        @Override
        public Map<String, List<String>> getHeaders() {
            return headers;
        }

        @Override
        public OutputStream getOutputStream() throws IOException {
            return outputStream;
        }

        @Override
        public BufferedWriter getWriter() throws IOException {
            return new BufferedWriter(
                    new OutputStreamWriter(getOutputStream(), StandardCharsets.UTF_8)
            );
        }

        /**
         * Function headers impl.
         */
        private final class GoogleFunctionHeaders extends GoogleMultiValueMap implements HttpHeaders {
            GoogleFunctionHeaders(ConversionService conversionService) {
                super(getHeaders());
                setConversionService(conversionService);
            }
        }
    }
}
