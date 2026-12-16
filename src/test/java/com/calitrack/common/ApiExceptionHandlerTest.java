package com.calitrack.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.context.request.ServletWebRequest;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();
    private final ServletWebRequest request = new ServletWebRequest(new MockHttpServletRequest());

    @Test
    void unexpectedErrorHidesInternalDetail() throws Exception {
        var sqlFailure = new DataIntegrityViolationException("INSERT INTO diary_entries violates foreign key");

        ResponseEntity<Object> response = handler.handleUnexpected(sqlFailure, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        var problem = (ProblemDetail) response.getBody();
        assertThat(problem.getDetail()).isEqualTo(ApiExceptionHandler.UNEXPECTED_ERROR_MESSAGE);
        assertThat(problem.getProperties()).containsEntry("message", ApiExceptionHandler.UNEXPECTED_ERROR_MESSAGE);
        assertThat(problem.toString()).doesNotContain("diary_entries");
    }

    @Test
    void accessDeniedIsLeftToSpringSecurity() {
        assertThatThrownBy(() -> handler.handleUnexpected(new AccessDeniedException("no"), request))
                .isInstanceOf(AccessDeniedException.class);
    }
}
