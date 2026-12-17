package com.calitrack.food;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.calitrack.common.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/foods")
public class FoodController {

    private final FoodService foodService;

    public FoodController(FoodService foodService) {
        this.foodService = foodService;
    }

    @GetMapping
    public List<FoodSummary> search(@AuthenticationPrincipal Jwt jwt, @RequestParam("q") String text,
            @RequestParam(name = "limit", defaultValue = "20") int limit) {
        return foodService.search(CurrentUser.id(jwt), text, limit);
    }

    @GetMapping("/{id}")
    public FoodDetail get(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        return foodService.get(CurrentUser.id(jwt), id);
    }

    @GetMapping("/recent")
    public List<FoodSummary> recent(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "limit", defaultValue = "10") int limit) {
        return foodService.recent(CurrentUser.id(jwt), limit);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FoodDetail create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateFoodRequest request) {
        return foodService.create(CurrentUser.id(jwt), request);
    }

    @GetMapping("/barcode/{code}")
    public FoodDetail byBarcode(@AuthenticationPrincipal Jwt jwt, @PathVariable("code") String code) {
        return foodService.findByBarcode(CurrentUser.id(jwt), code);
    }
}
