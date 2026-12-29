package com.paisabuddy.backend.service;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user no longer exists"));
    }

    @Transactional
    public User lockCurrentUser() {
        User current = getCurrentUser();
        return userRepository.findByIdForUpdate(current.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user no longer exists"));
    }

    public User requireCurrentUserId(Long suppliedId) {
        User current = getCurrentUser();
        if (suppliedId == null || !current.getId().equals(suppliedId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access another user's profile");
        }
        return current;
    }

    @Transactional
    public User updateIncome(User user, BigDecimal income) {
        user.setMonthlyIncome(income);
        return userRepository.save(user);
    }

    @Transactional
    public User updateProfile(User user, String name, BigDecimal income) {
        user.setName(name.trim());
        user.setMonthlyIncome(income);
        return userRepository.save(user);
    }
}
