package com.calitrack.diary;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.calitrack.common.CurrentUser;

import jakarta.validation.Valid;

/** The date is always sent by the app (the user's local day); the user id comes from the token. */
@RestController
@RequestMapping("/api/diary")
public class DiaryController {

    private final DiaryService diaryService;

    public DiaryController(DiaryService diaryService) {
        this.diaryService = diaryService;
    }

    @GetMapping
    public DiaryDayResponse day(@AuthenticationPrincipal Jwt jwt,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return diaryService.getDay(CurrentUser.id(jwt), date);
    }

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public DiaryEntryResponse add(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateDiaryEntryRequest request) {
        return diaryService.addEntry(CurrentUser.id(jwt), request);
    }

    @PutMapping("/entries/{id}")
    public DiaryEntryResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id,
            @Valid @RequestBody UpdateDiaryEntryRequest request) {
        return diaryService.updateEntry(CurrentUser.id(jwt), id, request);
    }

    @DeleteMapping("/entries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") long id) {
        diaryService.deleteEntry(CurrentUser.id(jwt), id);
    }
}
