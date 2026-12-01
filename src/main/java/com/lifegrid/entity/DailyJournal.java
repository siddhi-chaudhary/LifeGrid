package com.lifegrid.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "daily_journals")
public class DailyJournal extends BaseEntity {

    @Column(name = "journal_date", nullable = false)
    private LocalDate journalDate;

    @Column(name = "mood", length = 20)
    private String mood;

    @Column(name = "daily_notes", columnDefinition = "TEXT")
    private String dailyNotes;

    @Column(name = "thoughts", columnDefinition = "TEXT")
    private String thoughts;

    @Column(name = "feeling", columnDefinition = "TEXT")
    private String feeling;

    @Column(name = "went_well", columnDefinition = "TEXT")
    private String wentWell;

    @Column(name = "could_improve", columnDefinition = "TEXT")
    private String couldImprove;

    @Column(name = "highlights", columnDefinition = "TEXT")
    private String highlights;

    @Column(name = "reflection", columnDefinition = "TEXT")
    private String reflection;

    public LocalDate getJournalDate() { return journalDate; }
    public void setJournalDate(LocalDate journalDate) { this.journalDate = journalDate; }

    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }

    public String getDailyNotes() { return dailyNotes; }
    public void setDailyNotes(String dailyNotes) { this.dailyNotes = dailyNotes; }

    public String getThoughts() { return thoughts; }
    public void setThoughts(String thoughts) { this.thoughts = thoughts; }

    public String getFeeling() { return feeling; }
    public void setFeeling(String feeling) { this.feeling = feeling; }

    public String getWentWell() { return wentWell; }
    public void setWentWell(String wentWell) { this.wentWell = wentWell; }

    public String getCouldImprove() { return couldImprove; }
    public void setCouldImprove(String couldImprove) { this.couldImprove = couldImprove; }

    public String getHighlights() { return highlights; }
    public void setHighlights(String highlights) { this.highlights = highlights; }

    public String getReflection() { return reflection; }
    public void setReflection(String reflection) { this.reflection = reflection; }

}
