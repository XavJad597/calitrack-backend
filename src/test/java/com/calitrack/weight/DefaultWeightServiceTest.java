package com.calitrack.weight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;

class DefaultWeightServiceTest {

    private static final UUID USER = UUID.randomUUID();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);
    private static final BigDecimal KG = new BigDecimal("70.6");

    private final WeightRepository repo = mock(WeightRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneOffset.UTC);
    private final DefaultWeightService service = new DefaultWeightService(repo, clock);

    @Test
    void listReturnsTheRepositoryOrder() {
        List<WeightResponse> newestFirst = List.of(new WeightResponse(2, TODAY, KG, null),
                new WeightResponse(1, TODAY.minusDays(3), new BigDecimal("72.0"), "start"));
        when(repo.findAll(USER)).thenReturn(newestFirst);

        assertThat(service.list(USER)).isEqualTo(newestFirst);
    }

    @Test
    void addStoresTheWeighInAndReturnsIt() {
        WeightResponse saved = new WeightResponse(7, TODAY, KG, "after run");
        when(repo.insert(USER, TODAY, KG, "after run")).thenReturn(saved);

        assertThat(service.add(USER, new AddWeightRequest(TODAY, KG, "after run"))).isEqualTo(saved);
    }

    @Test
    void addTurnsABlankNoteIntoNoNote() {
        service.add(USER, new AddWeightRequest(TODAY, KG, "   "));

        verify(repo).insert(USER, TODAY, KG, null);
    }

    @Test
    void addTrimsTheNote() {
        service.add(USER, new AddWeightRequest(TODAY, KG, "  morning  "));

        verify(repo).insert(USER, TODAY, KG, "morning");
    }

    @Test
    void addAcceptsTomorrowBecauseOfTimeZones() {
        service.add(USER, new AddWeightRequest(TODAY.plusDays(1), KG, null));

        verify(repo).insert(USER, TODAY.plusDays(1), KG, null);
    }

    @Test
    void addRejectsADateAfterTomorrow() {
        assertThatThrownBy(() -> service.add(USER, new AddWeightRequest(TODAY.plusDays(2), KG, null)))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getFieldErrors()).containsKey("measuredOn");
                });
        verify(repo, never()).insert(any(), any(), any(), any());
    }

    @Test
    void addAnswers401WhenTheAccountIsGone() {
        when(repo.insert(USER, TODAY, KG, null)).thenThrow(new DataIntegrityViolationException("fk"));

        assertThatThrownBy(() -> service.add(USER, new AddWeightRequest(TODAY, KG, null)))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void deleteRemovesTheWeighIn() {
        when(repo.delete(USER, 5)).thenReturn(true);

        service.delete(USER, 5);

        verify(repo).delete(USER, 5);
    }

    @Test
    void deleteIs404WhenNothingWasDeleted() {
        when(repo.delete(USER, 5)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(USER, 5))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
