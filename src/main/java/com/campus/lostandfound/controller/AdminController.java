package com.campus.lostandfound.controller;

import com.campus.lostandfound.model.*;
import com.campus.lostandfound.repository.*;
import com.campus.lostandfound.service.AdminAuditService;
import com.campus.lostandfound.service.AppSettingsService;
import com.campus.lostandfound.service.FileStorageService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Locale;
import java.util.Set;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private static final Set<String> CATEGORIES = Set.of(
            "Mobile Phone", "Laptop", "Wallet", "ID Card", "Keys", "Bag", "Water Bottle", "Earphones", "Other");
    private final UserRepository users;
    private final ItemRepository items;
    private final ClaimAttemptRepository attempts;
    private final AdminAuditRepository audit;
    private final AdminAuditService auditService;
    private final AppSettingsService settings;
    private final PasswordEncoder encoder;
    private final FileStorageService files;

    public AdminController(UserRepository users, ItemRepository items, ClaimAttemptRepository attempts,
                           AdminAuditRepository audit, AdminAuditService auditService,
                           AppSettingsService settings, PasswordEncoder encoder, FileStorageService files) {
        this.users = users;
        this.items = items;
        this.attempts = attempts;
        this.audit = audit;
        this.auditService = auditService;
        this.settings = settings;
        this.encoder = encoder;
        this.files = files;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("users", users.findAll());
        model.addAttribute("items", items.findAllByOrderByIdDesc());
        model.addAttribute("attempts", attempts.findTop100ByOrderByAttemptTimeDesc());
        model.addAttribute("audit", audit.findTop100ByOrderByCreatedAtDesc());
        model.addAttribute("lostCount", items.countByStatus(ItemStatus.LOST));
        model.addAttribute("foundCount", items.countByStatus(ItemStatus.FOUND));
        model.addAttribute("claimedCount", items.countByStatus(ItemStatus.CLAIMED));
        model.addAttribute("stuckCount", items.countByStatus(ItemStatus.VERIFIED_PENDING_HANDOVER));
        model.addAttribute("attemptLimit", settings.getInt("attemptLimit", 3));
        model.addAttribute("pendingExpiryDays", settings.getInt("pendingExpiryDays", 7));
        model.addAttribute("requiredMatches", settings.getInt("requiredMatches", 4));
        return "admin-dashboard";
    }

    @PostMapping("/users/security")
    public String createSecurity(@RequestParam String rollNumber, @RequestParam String password,
                                 Authentication auth, RedirectAttributes flash) {
        String roll = rollNumber == null ? "" : rollNumber.trim().toUpperCase(Locale.ROOT);
        if (!roll.matches("[A-Z0-9]{10}") || !strongPassword(password) || users.existsByRollNumber(roll)) {
            flash.addFlashAttribute("error", "Use a unique 10-character roll number and a strong password.");
            return "redirect:/admin/dashboard";
        }
        User staff = new User();
        staff.setRollNumber(roll);
        staff.setPassword(encoder.encode(password));
        staff.setRole(UserRole.SECURITY);
        users.save(staff);
        auditService.record(auth.getName(), "SECURITY_CREATED", roll);
        flash.addFlashAttribute("success", "Security account created.");
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        User user = users.findById(id).orElse(null);
        if (user == null || (user.getRole() == UserRole.ADMIN && user.isEnabled()
                && users.countByRoleAndEnabledTrue(UserRole.ADMIN) <= 1)) {
            flash.addFlashAttribute("error", "That account cannot be disabled.");
            return "redirect:/admin/dashboard";
        }
        user.setEnabled(!user.isEnabled());
        users.save(user);
        auditService.record(auth.getName(), user.isEnabled() ? "USER_ENABLED" : "USER_DISABLED", user.getRollNumber());
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/users/{id}/unlock")
    public String unlockUser(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        User user = users.findById(id).orElse(null);
        if (user == null) {
            flash.addFlashAttribute("error", "User not found.");
            return "redirect:/admin/dashboard";
        }
        user.setFailedAttempts(0);
        user.setLockTime(null);
        users.save(user);
        auditService.record(auth.getName(), "USER_UNLOCKED", user.getRollNumber());
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/users/{id}/reset-password")
    public String resetPassword(@PathVariable Long id, @RequestParam String newPassword,
                                Authentication auth, RedirectAttributes flash) {
        User user = users.findById(id).orElse(null);
        if (user == null || !strongPassword(newPassword)) {
            flash.addFlashAttribute("error", "Use a password with at least 12 characters, upper/lowercase letters, a number, and a symbol.");
            return "redirect:/admin/dashboard";
        }
        user.setPassword(encoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockTime(null);
        users.save(user);
        auditService.record(auth.getName(), "PASSWORD_RESET", user.getRollNumber());
        flash.addFlashAttribute("success", "Password reset. Share the temporary password with the user securely.");
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/items/{id}/edit")
    public String editItem(@PathVariable Long id, @RequestParam String category,
                           @RequestParam String location, @RequestParam String description,
                           Authentication auth, RedirectAttributes flash) {
        Item item = items.findById(id).orElse(null);
        if (item == null || !CATEGORIES.contains(category) || location == null || location.isBlank()
                || location.length() > 120 || description == null || description.length() > 500) {
            flash.addFlashAttribute("error", "Item not found or one or more values are invalid.");
            return "redirect:/admin/dashboard";
        }
        item.setCategory(category);
        item.setLocation(location.trim());
        item.setDescription(description.trim());
        items.save(item);
        auditService.record(auth.getName(), "ITEM_EDITED", "Item #" + id);
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/items/{id}/status")
    public String setItemStatus(@PathVariable Long id, @RequestParam ItemStatus status,
                                Authentication auth, RedirectAttributes flash) {
        Item item = items.findById(id).orElse(null);
        if (item == null || status == null || status == ItemStatus.VERIFIED_PENDING_HANDOVER
                || status == ItemStatus.AWAITING_SECURITY) {
            flash.addFlashAttribute("error", "Choose a valid resolution status.");
            return "redirect:/admin/dashboard";
        }
        item.setStatus(status);
        item.setPendingSince(null);
        items.save(item);
        auditService.record(auth.getName(), "ITEM_STATUS_OVERRIDDEN", "Item #" + id + " -> " + status);
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/items/{id}/delete")
    public String deleteItem(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        Item item = items.findById(id).orElse(null);
        if (item == null) {
            flash.addFlashAttribute("error", "Item not found.");
            return "redirect:/admin/dashboard";
        }
        files.deleteStoredFile(item.getPhotoPath());
        attempts.deleteByItemId(id);
        items.delete(item);
        auditService.record(auth.getName(), "ITEM_DELETED", "Item #" + id);
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/settings")
    public String saveSettings(@RequestParam int requiredMatches, @RequestParam int attemptLimit,
                               @RequestParam int pendingExpiryDays, Authentication auth,
                               RedirectAttributes flash) {
        if (requiredMatches < 1 || requiredMatches > 5 || attemptLimit < 1 || attemptLimit > 10
                || pendingExpiryDays < 1 || pendingExpiryDays > 90) {
            flash.addFlashAttribute("error", "Settings are outside the allowed ranges.");
            return "redirect:/admin/dashboard";
        }
        settings.setInt("requiredMatches", requiredMatches);
        settings.setInt("attemptLimit", attemptLimit);
        settings.setInt("pendingExpiryDays", pendingExpiryDays);
        auditService.record(auth.getName(), "POLICY_UPDATED",
                "requiredMatches=" + requiredMatches + ", attemptLimit=" + attemptLimit
                        + ", pendingExpiryDays=" + pendingExpiryDays);
        flash.addFlashAttribute("success", "Policy settings saved.");
        return "redirect:/admin/dashboard";
    }

    private boolean strongPassword(String password) {
        return password != null && password.length() >= 12
                && password.matches("(?s).*[a-z].*") && password.matches("(?s).*[A-Z].*")
                && password.matches("(?s).*\\d.*") && password.matches("(?s).*[^A-Za-z0-9].*");
    }
}
