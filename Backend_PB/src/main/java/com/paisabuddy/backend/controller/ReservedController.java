package com.paisabuddy.backend.controller;

import java.util.List;
import java.util.Map;

import com.paisabuddy.backend.dto.ReservedRequest;
import com.paisabuddy.backend.dto.ReservedResponse;
import com.paisabuddy.backend.service.ReservedService;
import com.paisabuddy.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reserved")
public class ReservedController {

    private final ReservedService reservedService;
    private final UserService userService;

    public ReservedController(ReservedService reservedService, UserService userService) {
        this.reservedService = reservedService;
        this.userService = userService;
    }

    @PostMapping("/check")
    public ResponseEntity<Map<String, Boolean>> checkFit(@Valid @RequestBody ReservedRequest request) {
        return ResponseEntity.ok(Map.of("fits", reservedService.fitsCurrentMonthSpendable(
                userService.getCurrentUser(), request.amount())));
    }

    @PostMapping
    public ResponseEntity<List<ReservedResponse>> add(@Valid @RequestBody ReservedRequest request,
                                                       @RequestParam(defaultValue = "false") boolean deferToNextMonth) {
        List<ReservedResponse> results = reservedService.addReserved(userService.getCurrentUser(), request, deferToNextMonth)
                .stream().map(ReservedResponse::from).toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(results);
    }

    @GetMapping
    public ResponseEntity<List<ReservedResponse>> getAll() {
        return ResponseEntity.ok(reservedService.getReserved(userService.getCurrentUser()).stream()
                .map(ReservedResponse::from).toList());
    }

    @PutMapping("/{id}/pay")
    public ResponseEntity<ReservedResponse> pay(@PathVariable Long id) {
        return ResponseEntity.ok(ReservedResponse.from(
                reservedService.markAsPaid(userService.getCurrentUser(), id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReserved(@PathVariable Long id) {
        reservedService.deleteReserved(userService.getCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }
}
