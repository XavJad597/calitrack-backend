package com.calitrack.weight;

import java.util.List;
import java.util.UUID;

public interface WeightService {

    /** All weigh-ins of the user, newest first. */
    List<WeightResponse> list(UUID userId);

    /** Adds a weigh-in. 400 for a date after tomorrow; a blank note is stored as no note. */
    WeightResponse add(UUID userId, AddWeightRequest request);

    /** 404 when the weigh-in does not exist or belongs to someone else. */
    void delete(UUID userId, long id);
}
