package com.lifegrid.controller;

import com.lifegrid.dto.DiaryDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.DiaryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/diary")
public class DiaryController {

    private final DiaryService diary;

    public DiaryController(DiaryService diary) {
        this.diary = diary;
    }

    @GetMapping("/{date}")
    public DiaryDtos.Response day(@AuthenticationPrincipal LifeGridUserDetails me,
                                  @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return diary.day(me.getId(), date);
    }
}
