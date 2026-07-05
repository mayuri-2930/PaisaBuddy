package com.paisabuddy.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.paisabuddy.backend.model.Reserved;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.service.ReservedService;
import com.paisabuddy.backend.service.UserService;

@RestController
@RequestMapping("/api/reserved")
public class ReservedController {

    private final ReservedService service;
    private final UserService userService;

    public ReservedController(ReservedService service, UserService userService) {
        this.service = service;
        this.userService = userService;
    }

    /**
     * Pre-check before creating a reserved expense.
     * Frontend calls this first; if fits == false, show a prompt asking the
     * user whether to start this month anyway or defer to next month.
     */
    @PostMapping("/check")
    public ResponseEntity<Map<String, Object>> checkFit(@RequestBody Reserved reserved) {
        User user = getAuthenticatedUser();
        if (user == null) return ResponseEntity.status(401).build();

        boolean fits = service.fitsCurrentMonthSpendable(user.getId(), reserved.getAmount());
        return ResponseEntity.ok(Map.of("fits", fits));
    }

    /**
     * Add a reserved entry.
     * @param deferToNextMonth query param — true if the user confirmed
     *        "start from next month" after seeing the insufficient-balance prompt.
     */
    @PostMapping
    public ResponseEntity<List<Reserved>> add(
            @RequestBody Reserved reserved,
            @RequestParam(defaultValue = "false") boolean deferToNextMonth) {

        User user = getAuthenticatedUser();
        if (user == null) return ResponseEntity.status(401).build();

        List<Reserved> saved = service.addReserved(user.getId(), reserved, deferToNextMonth);
        return ResponseEntity.ok(saved);
    }

    @GetMapping
    public ResponseEntity<List<Reserved>> getAll() {
        User user = getAuthenticatedUser();
        if (user == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(service.getReserved(user.getId()));
    }

    @PutMapping("/{id}/pay")
    public ResponseEntity<Reserved> pay(@PathVariable Long id) {
        return ResponseEntity.ok(service.markAsPaid(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReserved(@PathVariable Long id) {
        service.deleteReserved(id);
        return ResponseEntity.ok().build();
    }

    private User getAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return userService.findUserByEmail(auth.getName()).orElse(null);
    }
}