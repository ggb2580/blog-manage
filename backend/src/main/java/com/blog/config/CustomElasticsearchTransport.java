package com.blog.config;

import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransportBase;
import co.elastic.clients.transport.TransportOptions;
import co.elastic.clients.transport.http.TransportHttpClient;
import co.elastic.clients.transport.rest_client.RestClientHttpClient;
import org.elasticsearch.client.RestClient;

/**
 * Custom Elasticsearch transport that wraps the HTTP client to inject the
 * X-Elastic-Product header into responses, enabling compatibility with ES 7.x.
 */
public class CustomElasticsearchTransport extends ElasticsearchTransportBase {

    public CustomElasticsearchTransport(RestClient restClient, TransportOptions options, JsonpMapper mapper) {
        super(createHttpClient(restClient), options, mapper);
    }

    private static TransportHttpClient createHttpClient(RestClient restClient) {
        return new HeaderInjectingHttpClient(new RestClientHttpClient(restClient));
    }
}
