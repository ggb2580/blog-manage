package com.blog.config;

import co.elastic.clients.transport.TransportOptions;
import co.elastic.clients.transport.http.TransportHttpClient;
import co.elastic.clients.util.BinaryData;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Wraps a TransportHttpClient to inject the X-Elastic-Product header into responses,
 * enabling compatibility with Elasticsearch 7.x servers.
 */
public class HeaderInjectingHttpClient implements TransportHttpClient {

    private final TransportHttpClient delegate;

    public HeaderInjectingHttpClient(TransportHttpClient delegate) {
        this.delegate = delegate;
    }

    @Override
    public Response performRequest(String method, Node node, Request request, TransportOptions options) throws IOException {
        Response response = delegate.performRequest(method, node, request, options);
        return new ResponseWrapper(response);
    }

    @Override
    public java.util.concurrent.CompletableFuture<Response> performRequestAsync(String method, Node node, Request request, TransportOptions options) {
        return delegate.performRequestAsync(method, node, request, options)
                .thenApply(ResponseWrapper::new);
    }

    @Override
    public TransportOptions createOptions(TransportOptions options) {
        return delegate.createOptions(options);
    }

    @Override
    public void close() throws IOException {
        delegate.close();
    }

    private static class ResponseWrapper implements Response {
        private final Response delegate;

        ResponseWrapper(Response delegate) {
            this.delegate = delegate;
        }

        @Override
        public Node node() {
            return delegate.node();
        }

        @Override
        public int statusCode() {
            return delegate.statusCode();
        }

        @Override
        public String header(String name) {
            if ("X-Elastic-Product".equals(name)) {
                String value = delegate.header(name);
                if (value == null) {
                    return "Elasticsearch";
                }
            }
            return delegate.header(name);
        }

        @Override
        public List<String> headers(String name) {
            if ("X-Elastic-Product".equals(name)) {
                List<String> values = delegate.headers(name);
                if (values == null || values.isEmpty()) {
                    return List.of("Elasticsearch");
                }
            }
            return delegate.headers(name);
        }

        @Override
        public BinaryData body() throws IOException {
            return delegate.body();
        }

        @Override
        public Object originalResponse() {
            return delegate.originalResponse();
        }

        @Override
        public void close() throws IOException {
            delegate.close();
        }
    }
}
