package com.calitrack.profile;

import java.util.UUID;

/** Saves the onboarding result. Controllers depend on this interface. */
public interface ProfileService {

    /**
     * Stores profile, calorie target (with macros) and the starting weight for the user.
     * 400 if the user is under 18; 401 if the account no longer exists.
     */
    void save(UUID userId, ProfileRequest request);
}
