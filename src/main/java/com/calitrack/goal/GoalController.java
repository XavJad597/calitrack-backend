package com.calitrack.goal;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.calitrack.common.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/me/goal")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public GoalResponse get(@AuthenticationPrincipal Jwt jwt) {
        return goalService.getCurrent(CurrentUser.id(jwt));
    }

    @PutMapping
    public GoalResponse adjust(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GoalRequest request) {
        return goalService.adjustTarget(CurrentUser.id(jwt), request.targetKcal());
    }
}
