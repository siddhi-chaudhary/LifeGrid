package com.lifegrid.service;

import com.lifegrid.dto.JournalDtos;
import com.lifegrid.entity.DailyJournal;
import com.lifegrid.repository.DailyJournalRepository;
import com.lifegrid.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** One journal row per user per date; it feeds both the diary page and the Journal tab. */
@Service
public class JournalService {

    private final DailyJournalRepository journals;
    private final UserRepository users;

    public JournalService(DailyJournalRepository journals, UserRepository users) {
        this.journals = journals;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public JournalDtos.Response get(Long userId, LocalDate date) {
        return journals.findByUserIdAndJournalDate(userId, date).map(this::toResponse).orElseGet(() -> empty(date));
    }

    @Transactional
    public JournalDtos.Response save(Long userId, LocalDate date, JournalDtos.Request request) {
        DailyJournal journal = journals.findByUserIdAndJournalDate(userId, date).orElseGet(() -> {
            DailyJournal created = new DailyJournal();
            created.setUser(users.getReferenceById(userId));
            created.setJournalDate(date);
            return created;
        });
        if (request.mood() != null) journal.setMood(Text.clean(request.mood()));
        if (request.dailyNotes() != null) journal.setDailyNotes(request.dailyNotes());
        if (request.thoughts() != null) journal.setThoughts(request.thoughts());
        if (request.feeling() != null) journal.setFeeling(request.feeling());
        if (request.wentWell() != null) journal.setWentWell(request.wentWell());
        if (request.couldImprove() != null) journal.setCouldImprove(request.couldImprove());
        if (request.highlights() != null) journal.setHighlights(request.highlights());
        if (request.reflection() != null) journal.setReflection(request.reflection());
        return toResponse(journals.save(journal));
    }

    @Transactional
    public void delete(Long userId, LocalDate date) {
        Optional<DailyJournal> journal = journals.findByUserIdAndJournalDate(userId, date);
        journal.ifPresent(journals::delete);
    }

    /** Most recent journal days, newest first. */
    @Transactional(readOnly = true)
    public List<JournalDtos.Response> recent(Long userId, int limit) {
        int size = Math.max(1, Math.min(limit, 200));
        return journals.findByUserIdOrderByJournalDateDesc(userId, PageRequest.of(0, size)).stream()
                .map(this::toResponse).toList();
    }

    private JournalDtos.Response empty(LocalDate date) {
        return new JournalDtos.Response(date, null, "", "", "", "", "", "", "");
    }

    private String nz(String value) {
        return value == null ? "" : value;
    }

    private JournalDtos.Response toResponse(DailyJournal j) {
        return new JournalDtos.Response(j.getJournalDate(), j.getMood(), nz(j.getDailyNotes()), nz(j.getThoughts()),
                nz(j.getFeeling()), nz(j.getWentWell()), nz(j.getCouldImprove()), nz(j.getHighlights()), nz(j.getReflection()));
    }
}
