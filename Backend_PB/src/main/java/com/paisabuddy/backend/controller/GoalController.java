package com.paisabuddy.backend.controller;

import java.util.List;

import com.paisabuddy.backend.dto.GoalRequest;
import com.paisabuddy.backend.dto.GoalContributionRequest;
import com.paisabuddy.backend.dto.GoalResponse;
import com.paisabuddy.backend.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @PostMapping
    public ResponseEntity<GoalResponse> createGoal(@Valid @RequestBody GoalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(goalService.createGoal(request));
    }

    @GetMapping
    public ResponseEntity<List<GoalResponse>> getGoals() {
        return ResponseEntity.ok(goalService.getGoalSummaries());
    }

    @PostMapping("/{goalId}/contribute")
    public ResponseEntity<GoalResponse> contributeToGoal(@PathVariable Long goalId,
                                                          @Valid @RequestBody GoalContributionRequest request) {
        return ResponseEntity.ok(goalService.contributeAndSummarize(goalId, request.getAmount()));
    }
}
