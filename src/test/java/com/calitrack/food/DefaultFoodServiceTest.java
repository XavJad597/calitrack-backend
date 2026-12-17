package com.calitrack.food;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import java.math.BigDecimal;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import com.calitrack.food.off.OffProductImporter;

class DefaultFoodServiceTest {

    private static final UUID USER = UUID.randomUUID();
    private final FoodRepository repo = mock(FoodRepository.class);
    private final OffProductImporter offImporter = mock(OffProductImporter.class);
    private final DefaultFoodService service = new DefaultFoodService(repo, offImporter);

    @Test
    void searchTrimsTextAndPassesLimit() {
        when(repo.search(USER, "roti", 20)).thenReturn(List.of());

        service.search(USER, "  roti ", 20);

        verify(repo).search(USER, "roti", 20);
    }

    @Test
    void searchClampsLimit() {
        service.search(USER, "roti", 500);
        service.search(USER, "roti", 0);

        verify(repo).search(USER, "roti", 50);
        verify(repo).search(USER, "roti", 1);
    }

    @Test
    void searchRejectsTooShortText() {
        assertThatThrownBy(() -> service.search(USER, " a ", 20))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getFieldErrors()).containsKey("q");
                });
        verify(repo, never()).search(any(), any(), anyInt());
    }

    @Test
    void getIs404WhenFoodNotVisible() {
        when(repo.findVisible(USER, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(USER, 7L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ---- barcode ----

    @Test
    void findByBarcodeReturnsTheMatchingFood() {
        FoodDetail detail = new FoodDetail(5, "OFF", "Pindakaas", null, "8710398000000", "G", new BigDecimal("600"),
                null, null, null, true, null, List.of());
        when(repo.findIdByBarcode(USER, List.of("8710398000000"))).thenReturn(Optional.of(5L));
        when(repo.findVisible(USER, 5L)).thenReturn(Optional.of(detail));

        assertThat(service.findByBarcode(USER, " 8710398000000 ")).isEqualTo(detail);
    }

    @Test
    void findByBarcodeMatchesUpcAAndEan13Forms() {
        when(repo.findIdByBarcode(any(), any())).thenReturn(Optional.empty());

        badRequest(() -> service.findByBarcode(USER, "012345678905"));
        badRequest(() -> service.findByBarcode(USER, "0012345678905"));

        verify(repo).findIdByBarcode(USER, List.of("012345678905", "0012345678905"));
        verify(repo).findIdByBarcode(USER, List.of("0012345678905", "012345678905"));
    }

    @Test
    void findByBarcodeImportsFromOpenFoodFactsOnAMiss() {
        FoodDetail detail = new FoodDetail(9, "OFF", "Nutella", "Ferrero", "3017620422003", "G",
                new BigDecimal("539"), null, null, null, false, null, List.of());
        when(repo.findIdByBarcode(USER, List.of("3017620422003"))).thenReturn(Optional.empty());
        when(offImporter.importByBarcode("3017620422003")).thenReturn(Optional.of(9L));
        when(repo.findVisible(USER, 9L)).thenReturn(Optional.of(detail));

        assertThat(service.findByBarcode(USER, "3017620422003")).isEqualTo(detail);
    }

    @Test
    void findByBarcodeSkipsOpenFoodFactsWhenWeAlreadyHaveIt() {
        when(repo.findIdByBarcode(USER, List.of("8710398000000"))).thenReturn(Optional.of(5L));
        when(repo.findVisible(USER, 5L)).thenReturn(Optional.of(mock(FoodDetail.class)));

        service.findByBarcode(USER, "8710398000000");

        verify(offImporter, never()).importByBarcode(any());
    }

    @Test
    void findByBarcodeIs404WhenUnknown() {
        when(repo.findIdByBarcode(any(), any())).thenReturn(Optional.empty());

        assertThat(badRequest(() -> service.findByBarcode(USER, "8710398000000")).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void findByBarcodeRejectsNonDigitsAndBadLengths() {
        for (String bad : new String[] { "abc12345678", "1234567", "123456789012345", " " }) {
            assertThat(badRequest(() -> service.findByBarcode(USER, bad)).getFieldErrors())
                    .containsKey("barcode");
        }
        verify(repo, never()).findIdByBarcode(any(), any());
    }

    // ---- create ----

    private static CreateFoodRequest food(boolean share, String barcode, String protein, String carbs, String fat,
            CreateFoodRequest.PortionRequest... portions) {
        return new CreateFoodRequest("  Roti kip ", " ", "G", new BigDecimal("200"),
                protein == null ? null : new BigDecimal(protein), carbs == null ? null : new BigDecimal(carbs),
                fat == null ? null : new BigDecimal(fat), share, barcode, List.of(portions));
    }

    private static CreateFoodRequest.PortionRequest portion(String label, String amount) {
        return new CreateFoodRequest.PortionRequest(label, new BigDecimal(amount));
    }

    private static ApiException badRequest(Runnable action) {
        try {
            action.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("expected an ApiException");
    }

    @Test
    void createPrivateFoodIsCustomWithTrimmedTextAndFirstPortionAsDefault() {
        when(repo.insertFood(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(11L);
        when(repo.findVisible(USER, 11L)).thenReturn(Optional.of(
                new FoodDetail(11, "CUSTOM", "Roti kip", null, null, "G", new BigDecimal("200"), null, null, null,
                        false, null, List.of())));

        service.create(USER, food(false, null, "10", "30", "5", portion(" 1 roti ", "250"), portion("1 pack", "400")));

        verify(repo).insertFood(USER, "CUSTOM", "Roti kip", null, null, "G", new BigDecimal("200"),
                new BigDecimal("10"), new BigDecimal("30"), new BigDecimal("5"));
        ArgumentCaptor<List<CreateFoodRequest.PortionRequest>> portions = ArgumentCaptor.forClass(List.class);
        verify(repo).insertPortions(eq(11L), portions.capture());
        assertThat(portions.getValue()).extracting(CreateFoodRequest.PortionRequest::label)
                .containsExactly("1 roti", "1 pack");
    }

    @Test
    void createSharedFoodIsCommunity() {
        when(repo.insertFood(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(12L);
        when(repo.findVisible(USER, 12L)).thenReturn(Optional.of(
                new FoodDetail(12, "COMMUNITY", "Roti kip", null, "8712345678901", "G", new BigDecimal("200"), null,
                        null, null, false, null, List.of())));

        service.create(USER, food(true, "8712345678901", null, null, null));

        verify(repo).insertFood(eq(USER), eq("COMMUNITY"), eq("Roti kip"), eq(null), eq("8712345678901"), eq("G"),
                any(), eq(null), eq(null), eq(null));
    }

    @Test
    void createRejectsMacrosOverOneHundredGrams() {
        ApiException e = badRequest(() -> service.create(USER, food(false, null, "50", "40", "20")));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(e.getFieldErrors()).containsKey("proteinPer100");
        verify(repo, never()).insertFood(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void createRejectsABarcodeOnAPrivateFood() {
        ApiException e = badRequest(() -> service.create(USER, food(false, "8712345678901", null, null, null)));

        assertThat(e.getFieldErrors()).containsKey("barcode");
    }

    @Test
    void createRejectsPortionsWithTheSameName() {
        ApiException e = badRequest(() -> service.create(USER,
                food(false, null, null, null, null, portion("1 roti", "250"), portion(" 1 ROTI ", "300"))));

        assertThat(e.getFieldErrors()).containsKey("portions");
    }

    @Test
    void createTurnsADuplicateBarcodeIntoAConflict() {
        when(repo.insertFood(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateKeyException("duplicate"));

        ApiException e = badRequest(() -> service.create(USER, food(true, "8712345678901", null, null, null)));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(repo, never()).insertPortions(anyLong(), any());
    }
}
