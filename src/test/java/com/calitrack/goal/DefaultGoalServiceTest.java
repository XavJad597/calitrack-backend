package com.calitrack.goal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;
import com.calitrack.profile.CalorieCalculator;

class DefaultGoalServiceTest {

    private static final UUID USER = UUID.randomUUID();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    private final GoalRepository repo = mock(GoalRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
    private final DefaultGoalService service = new DefaultGoalService(repo, clock);

    private GoalRepository.CurrentGoal goal(int target, String sex) {
        return new GoalRepository.CurrentGoal(TODAY, 1640, target, 100, 200, 50, new BigDecimal("80.0"), "MSJ-v1", sex);
    }

    @Test
    void getCurrentIncludesFloorForSex() {
        when(repo.findCurrent(USER)).thenReturn(Optional.of(goal(1700, "female")));

        assertThat(service.getCurrent(USER))
                .isEqualTo(new GoalResponse(TODAY, 1700, 1640, 1200, 100, 200, 50));
    }

    @Test
    void getCurrentIs404WithoutGoal() {
        when(repo.findCurrent(USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getCurrent(USER))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void adjustAddsGoalKeepingSuggestionAndRecalculatingMacros() {
        when(repo.findCurrent(USER)).thenReturn(Optional.of(goal(1700, "male")));

        service.adjustTarget(USER, 1900);

        verify(repo).insertGoal(USER, TODAY, 1640, 1900, CalorieCalculator.macros(1900), new BigDecimal("80.0"),
                "MSJ-v1");
    }

    @Test
    void adjustRejectsBelowFloorForMale() {
        when(repo.findCurrent(USER)).thenReturn(Optional.of(goal(1700, "male")));

        assertThatThrownBy(() -> service.adjustTarget(USER, 1499))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getFieldErrors()).containsKey("targetKcal");
                });
        verify(repo, never()).insertGoal(any(), any(), anyInt(), anyInt(), any(), any(), any());
    }

    @Test
    void adjustAcceptsExactFloorForFemale() {
        when(repo.findCurrent(USER)).thenReturn(Optional.of(goal(1700, "female")));

        service.adjustTarget(USER, 1200);

        verify(repo).insertGoal(USER, TODAY, 1640, 1200, CalorieCalculator.macros(1200), new BigDecimal("80.0"),
                "MSJ-v1");
    }
}
