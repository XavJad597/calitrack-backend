package com.calitrack.profile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;

@Service
public class DefaultProfileService implements ProfileService {

    static final String CALC_VERSION = "MSJ-v1";
    static final int MIN_AGE = 18;

    private final ProfileRepository profiles;
    private final Clock clock;

    public DefaultProfileService(ProfileRepository profiles, Clock clock) {
        this.profiles = profiles;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void save(UUID userId, ProfileRequest request) {
        LocalDate today = LocalDate.now(clock);
        int age = Period.between(request.dateOfBirth(), today).getYears();
        if (age < MIN_AGE) {
            throw ApiException.badRequest("dateOfBirth", "You must be 18 or older to use CaliTrack");
        }
        int suggested = CalorieCalculator.suggestedKcal(request.sex(), age, request.heightCm(), request.weightKg(),
                request.activityLevel(), request.objective());
        try {
            profiles.upsertProfile(userId, request.sex().toUpperCase(), request.dateOfBirth(), request.heightCm(),
                    dbActivity(request.activityLevel()), request.objective().toUpperCase());
            profiles.insertGoal(userId, today, suggested, request.targetKcal(),
                    CalorieCalculator.macros(request.targetKcal()), request.weightKg(), CALC_VERSION);
            profiles.insertWeight(userId, today, request.weightKg());
        } catch (DataIntegrityViolationException e) {
            // The only foreign key is users(id): the account was deleted while the token was still valid.
            throw ApiException.unauthorized("Account no longer exists");
        }
    }

    private static String dbActivity(String id) {
        return switch (id) {
            case "very" -> "VERY_ACTIVE";
            case "extra" -> "EXTRA_ACTIVE";
            default -> id.toUpperCase();
        };
    }
}
