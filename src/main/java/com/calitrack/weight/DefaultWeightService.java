package com.calitrack.weight;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;

@Service
public class DefaultWeightService implements WeightService {

    private final WeightRepository weights;
    private final Clock clock;

    public DefaultWeightService(WeightRepository weights, Clock clock) {
        this.weights = weights;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WeightResponse> list(UUID userId) {
        return weights.findAll(userId);
    }

    @Override
    @Transactional
    public WeightResponse add(UUID userId, AddWeightRequest request) {
        // The server clock is UTC; one day of slack covers every time zone.
        if (request.measuredOn().isAfter(LocalDate.now(clock).plusDays(1))) {
            throw ApiException.badRequest("measuredOn", "Date can't be in the future");
        }
        try {
            return weights.insert(userId, request.measuredOn(), request.weightKg(), blankToNull(request.note()));
        } catch (DataIntegrityViolationException e) {
            // The only foreign key is users(id): the account was deleted while the token was still valid.
            throw ApiException.unauthorized("Account no longer exists");
        }
    }

    @Override
    @Transactional
    public void delete(UUID userId, long id) {
        if (!weights.delete(userId, id)) {
            throw ApiException.notFound("Weigh-in not found");
        }
    }

    private static String blankToNull(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        return note.strip();
    }
}
