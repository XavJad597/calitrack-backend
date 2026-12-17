package com.calitrack.food.off;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Clock;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestOpenFoodFactsClientTest {

    private static final String PRODUCT_URL = "https://off.test/api/v2/product/3017620422003.json?fields="
            + "code,product_name,brands,nutriments,serving_size,serving_quantity,product_quantity_unit,categories_tags";

    private static final String NUTELLA = """
            {"code":"3017620422003","status":1,"status_verbose":"product found","product":{
              "code":"3017620422003","product_name":"Nutella","brands":"Ferrero, Nutella",
              "nutriments":{"energy-kcal_100g":539,"proteins_100g":6.3,"carbohydrates_100g":57.5,"fat_100g":30.9}}}
            """;

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://off.test");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final OffRequestThrottle throttle = new OffRequestThrottle(5, Duration.ofMinutes(1), Clock.systemUTC());
    private final RestOpenFoodFactsClient client = new RestOpenFoodFactsClient(builder.build(), throttle);

    @Test
    void readsAProductFromTheV2Api() {
        server.expect(requestTo(PRODUCT_URL)).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(NUTELLA, MediaType.APPLICATION_JSON));

        OffProduct product = client.fetchProduct("3017620422003").orElseThrow();

        assertThat(product.name()).isEqualTo("Nutella");
        assertThat(product.kcalPer100()).isEqualByComparingTo("539");
        server.verify();
    }

    @Test
    void aHttp404MeansUnknownProduct() {
        server.expect(requestTo(PRODUCT_URL)).andRespond(withResourceNotFound());

        assertThat(client.fetchProduct("3017620422003")).isEmpty();
    }

    @Test
    void statusZeroMeansUnknownProduct() {
        server.expect(requestTo(PRODUCT_URL))
                .andRespond(withSuccess("{\"code\":\"3017620422003\",\"status\":0}", MediaType.APPLICATION_JSON));

        assertThat(client.fetchProduct("3017620422003")).isEmpty();
    }

    @Test
    void aServerErrorIsReportedAsUnavailable() {
        server.expect(requestTo(PRODUCT_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.fetchProduct("3017620422003")).isInstanceOf(OffUnavailableException.class);
    }

    @Test
    void doesNotCallOffWhenTheRequestBudgetIsUsedUp() {
        OffRequestThrottle empty = new OffRequestThrottle(0, Duration.ofMinutes(1), Clock.systemUTC());
        RestOpenFoodFactsClient limited = new RestOpenFoodFactsClient(builder.build(), empty);

        assertThatThrownBy(() -> limited.fetchProduct("3017620422003")).isInstanceOf(OffUnavailableException.class);
        server.verify();
    }
}
