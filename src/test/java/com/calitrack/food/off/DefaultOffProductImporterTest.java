package com.calitrack.food.off;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;
import com.calitrack.food.FoodRepository;

class DefaultOffProductImporterTest {

    private static final String CODE = "3017620422003";

    private final OpenFoodFactsClient client = mock(OpenFoodFactsClient.class);
    private final BarcodeLookupRepository lookups = mock(BarcodeLookupRepository.class);
    private final FoodRepository foods = mock(FoodRepository.class);
    private final DefaultOffProductImporter importer = new DefaultOffProductImporter(client, lookups, foods);

    private static OffProduct product(String name, BigDecimal kcal) {
        return new OffProduct(CODE, name, "Ferrero", "G", kcal, null, null, null, null, null);
    }

    @Test
    void storesACompleteProductAndReturnsItsId() {
        OffProduct nutella = product("Nutella", new BigDecimal("539"));
        when(client.fetchProduct(CODE)).thenReturn(Optional.of(nutella));
        when(foods.upsertOffFood(nutella)).thenReturn(42L);

        assertThat(importer.importByBarcode(CODE)).contains(42L);
        verify(lookups, never()).rememberMiss(anyString(), anyString());
    }

    @Test
    void remembersAnUnknownProduct() {
        when(client.fetchProduct(CODE)).thenReturn(Optional.empty());

        assertThat(importer.importByBarcode(CODE)).isEmpty();
        verify(lookups).rememberMiss(CODE, BarcodeLookupRepository.NOT_FOUND);
    }

    @Test
    void remembersAProductWithoutCaloriesAndStoresNothing() {
        when(client.fetchProduct(CODE)).thenReturn(Optional.of(product("Mystery", null)));

        assertThat(importer.importByBarcode(CODE)).isEmpty();
        verify(lookups).rememberMiss(CODE, BarcodeLookupRepository.INCOMPLETE);
        verify(foods, never()).upsertOffFood(any());
    }

    @Test
    void doesNotAskOffAgainForARecentMiss() {
        when(lookups.hasRecentMiss(CODE, DefaultOffProductImporter.MISS_MEMORY)).thenReturn(true);

        assertThat(importer.importByBarcode(CODE)).isEmpty();
        verify(client, never()).fetchProduct(anyString());
    }

    @Test
    void offBeingDownIs503AndNothingIsRemembered() {
        when(client.fetchProduct(CODE)).thenThrow(new OffUnavailableException("down"));

        assertThatThrownBy(() -> importer.importByBarcode(CODE))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        verify(lookups, never()).rememberMiss(anyString(), anyString());
    }
}
