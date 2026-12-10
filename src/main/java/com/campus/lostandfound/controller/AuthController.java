package com.campus.lostandfound.controller;

import com.campus.lostandfound.model.User;
import com.campus.lostandfound.model.UserRole;
import com.campus.lostandfound.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class AuthController {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    
    @Value("${app.registration.allowed-roll-numbers:}")
    private String allowedRollNumbers;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/login") public String login() { return "login"; }
    @GetMapping("/register") public String register() { return "register"; }

    @PostMapping("/register")
    public String processRegister(@RequestParam String rollNumber, @RequestParam String password, RedirectAttributes redirectAttrs) {
        String roll = rollNumber.trim().toUpperCase();
        
        if (!roll.matches("^[A-Z0-9]{10}$")) {
            redirectAttrs.addFlashAttribute("error", "Roll Number must be exactly 10 alphanumeric characters.");
            return "redirect:/register";
        }
        
        if (password.length() < 12 || !password.matches("(?s).*[a-z].*")
                || !password.matches("(?s).*[A-Z].*") || !password.matches("(?s).*\\d.*")
                || !password.matches("(?s).*[^A-Za-z0-9].*")) {
            redirectAttrs.addFlashAttribute("error", "Use at least 12 characters with upper/lowercase letters, a number, and a symbol.");
            return "redirect:/register";
        }
        
        if (password.toUpperCase().contains(roll)) {
            redirectAttrs.addFlashAttribute("error", "Password cannot contain your Roll Number.");
            return "redirect:/register";
        }
        
        Set<String> allowed = Arrays.stream(allowedRollNumbers.split(","))
                .map(String::trim).filter(value -> !value.isBlank()).map(String::toUpperCase)
                .collect(Collectors.toSet());
                
        // Allows 25071A batch, ADMIN prefix, SEC prefix, or explicitly allowed list
        boolean isAllowed = roll.contains("25071A") || roll.startsWith("ADMIN") || roll.startsWith("SEC") || allowed.contains(roll);
        
        if (!isAllowed) {
            redirectAttrs.addFlashAttribute("error", "Registration is restricted to the 25071A batch, admin, security, or explicitly allowed roll numbers.");
            return "redirect:/register";
        }
        
        if (userRepository.existsByRollNumber(roll)) {
            redirectAttrs.addFlashAttribute("error", "Unable to complete registration. Check your details or contact the administrator.");
            return "redirect:/register";
        }

        User user = new User();
        user.setRollNumber(roll);
        user.setPassword(passwordEncoder.encode(password));
        
        // Dynamically assign role based on prefix typed
        if (roll.startsWith("ADMIN")) {
            user.setRole(UserRole.ADMIN);
        } else if (roll.startsWith("SEC")) {
            user.setRole(UserRole.SECURITY);
        } else {
            user.setRole(UserRole.STUDENT);
        }
        
        userRepository.save(user);

        redirectAttrs.addFlashAttribute("success", "Registration successful. Please login.");
        return "redirect:/login";
    }
}