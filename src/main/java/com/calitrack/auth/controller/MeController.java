package com.calitrack.auth.controller;

import com.calitrack.auth.UserRepository;
import com.calitrack.auth.response.MeResponse;
import com.calitrack.entities.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.calitrack.common.ApiException;
import com.calitrack.common.CurrentUser;

/** The first protected endpoint: proves that a valid access token is required and read correctly. */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final UserRepository users;

    public MeController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        User user = users.findById(CurrentUser.id(jwt))
                .orElseThrow(() -> ApiException.unauthorized("Account no longer exists"));
        return new MeResponse(user.getId(), user.getEmail());
    }
}
