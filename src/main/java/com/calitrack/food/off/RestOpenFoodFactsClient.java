package com.calitrack.food.off;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.calitrack.common.AppProperties;

/** Reads products from the OFF v2 API (v3 is still changing shape; v2 has documented nutrient keys). */
@Component
public class RestOpenFoodFactsClient implements OpenFoodFactsClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(5);
    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() {
    };

    private final RestClient http;
    private final OffRequestThrottle throttle;

    @Autowired
    public RestOpenFoodFactsClient(AppProperties properties,
            @Value("${app.off-base-url:https://world.openfoodfacts.org}") String baseUrl,
            OffRequestThrottle throttle) {
        this(RestClient.builder().requestFactory(timeoutFactory())
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.USER_AGENT, properties.offUserAgent())
                .build(), throttle);
    }

    RestOpenFoodFactsClient(RestClient http, OffRequestThrottle throttle) {
        this.http = http;
        this.throttle = throttle;
    }

    @Override
    public Optional<OffProduct> fetchProduct(String barcode) {
        if (!throttle.tryAcquire()) {
            throw new OffUnavailableException("Open Food Facts request budget used up");
        }
        try {
            Map<String, Object> body = http.get()
                    .uri("/api/v2/product/{barcode}.json?fields=" + OffProductMapper.FIELDS, barcode)
                    .retrieve()
                    .body(JSON_OBJECT);
            return OffProductMapper.map(body, barcode);
        } catch (HttpClientErrorException.NotFound unknownProduct) {
            return Optional.empty();
        } catch (RestClientException failure) {
            throw new OffUnavailableException("Open Food Facts did not answer", failure);
        }
    }

    private static SimpleClientHttpRequestFactory timeoutFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }
}
