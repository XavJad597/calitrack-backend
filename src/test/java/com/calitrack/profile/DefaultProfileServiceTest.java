package com.calitrack.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;

class DefaultProfileServiceTest {

    private static final UUID USER = UUID.randomUUID();
    private final ProfileRepository repo = mock(ProfileRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
    private final DefaultProfileService service = new DefaultProfileService(repo, clock);

    private ProfileRequest request(LocalDate dob, String activity) {
        return new ProfileRequest("male", dob, new BigDecimal("180"), new BigDecimal("80"), activity, "lose", 1700);
    }

    @Test
    void savesProfileGoalAndWeight() {
        // Born 1996-12-01: exactly 30 on the fixed date -> suggested 1640 (see CalorieCalculatorTest)
        service.save(USER, request(LocalDate.of(1996, 12, 1), "sedentary"));

        verify(repo).upsertProfile(USER, "MALE", LocalDate.of(1996, 12, 1), new BigDecimal("180"), "SEDENTARY", "LOSE");
        verify(repo).insertGoal(USER, LocalDate.of(2026, 12, 1), 1640, 1700, CalorieCalculator.macros(1700),
                new BigDecimal("80"), "MSJ-v1");
        verify(repo).insertWeight(USER, LocalDate.of(2026, 12, 1), new BigDecimal("80"));
    }

    @Test
    void mapsLongActivityIdsToDatabaseValues() {
        service.save(USER, request(LocalDate.of(1990, 1, 1), "very"));
        verify(repo).upsertProfile(USER, "MALE", LocalDate.of(1990, 1, 1), new BigDecimal("180"), "VERY_ACTIVE", "LOSE");
    }

    @Test
    void rejectsUnder18() {
        // 18th birthday is tomorrow
        assertThatThrownBy(() -> service.save(USER, request(LocalDate.of(2008, 12, 2), "light")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getFieldErrors()).containsKey("dateOfBirth");
                });
        verify(repo, never()).insertGoal(any(), any(), anyInt(), anyInt(), any(), any(), any());
    }

    @Test
    void acceptsExactly18() {
        service.save(USER, request(LocalDate.of(2008, 12, 1), "light"));
        verify(repo).insertWeight(USER, LocalDate.of(2026, 12, 1), new BigDecimal("80"));
    }
}
