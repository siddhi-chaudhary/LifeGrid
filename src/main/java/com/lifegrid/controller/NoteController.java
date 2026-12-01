package com.lifegrid.controller;

import com.lifegrid.dto.NoteDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService notes;

    public NoteController(NoteService notes) {
        this.notes = notes;
    }

    @GetMapping
    public List<NoteDtos.Response> list(@AuthenticationPrincipal LifeGridUserDetails me,
                                        @RequestParam(required = false) String q,
                                        @RequestParam(required = false) String category) {
        return notes.list(me.getId(), q, category);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteDtos.Response create(@AuthenticationPrincipal LifeGridUserDetails me,
                                    @Valid @RequestBody NoteDtos.Request request) {
        return notes.create(me.getId(), request);
    }

    @PutMapping("/{id}")
    public NoteDtos.Response update(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                    @Valid @RequestBody NoteDtos.Request request) {
        return notes.update(me.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        notes.delete(me.getId(), id);
    }
}
