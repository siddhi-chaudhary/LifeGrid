package com.lifegrid.controller;

import com.lifegrid.dto.JournalDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.JournalService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/journal")
public class JournalController {

    private final JournalService journal;

    public JournalController(JournalService journal) {
        this.journal = journal;
    }

    @GetMapping
    public List<JournalDtos.Response> recent(@AuthenticationPrincipal LifeGridUserDetails me,
                                             @RequestParam(defaultValue = "30") int limit) {
        return journal.recent(me.getId(), limit);
    }

    @GetMapping("/{date}")
    public JournalDtos.Response get(@AuthenticationPrincipal LifeGridUserDetails me,
                                    @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return journal.get(me.getId(), date);
    }

    @PutMapping("/{date}")
    public JournalDtos.Response save(@AuthenticationPrincipal LifeGridUserDetails me,
                                     @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                     @Valid @RequestBody JournalDtos.Request request) {
        return journal.save(me.getId(), date, request);
    }

    @DeleteMapping("/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LifeGridUserDetails me,
                       @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        journal.delete(me.getId(), date);
    }
}
