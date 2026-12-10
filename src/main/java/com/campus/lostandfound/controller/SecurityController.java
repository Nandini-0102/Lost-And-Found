package com.campus.lostandfound.controller;

import com.campus.lostandfound.model.*;
import com.campus.lostandfound.repository.ClaimAttemptRepository;
import com.campus.lostandfound.repository.ItemRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/security")
public class SecurityController {
    private final ItemRepository itemRepository;
    private final ClaimAttemptRepository attempts;

    public SecurityController(ItemRepository itemRepository, ClaimAttemptRepository attempts) {
        this.itemRepository = itemRepository;
        this.attempts = attempts;
    }

    @GetMapping("/dashboard")
    public String securityDashboard(Model model) {
        model.addAttribute("items", itemRepository.findAllByOrderByIdDesc());
        var recentAttempts = attempts.findTop100ByOrderByAttemptTimeDesc();
        model.addAttribute("attempts", recentAttempts);
        Map<Long, ClaimAttempt> verifiedByItem = new HashMap<>();
        for (ClaimAttempt attempt : recentAttempts) {
            if ("VERIFIED".equals(attempt.getResult())) {
                verifiedByItem.putIfAbsent(attempt.getItem().getId(), attempt);
            }
        }
        model.addAttribute("verifiedByItem", verifiedByItem);
        return "security-dashboard";
    }

    @PostMapping("/receive/{itemId}")
    @Transactional
    public String receiveHandover(@PathVariable Long itemId, RedirectAttributes redirectAttrs) {
        Item item = itemRepository.findByIdForUpdate(itemId).orElse(null);
        if (item == null || item.getStatus() != ItemStatus.AWAITING_SECURITY) {
            redirectAttrs.addFlashAttribute("error", "This item is not waiting for security custody.");
            return "redirect:/security/dashboard";
        }
        item.setStatus(ItemStatus.FOUND);
        redirectAttrs.addFlashAttribute("success", "Custody recorded. The item is now available for verified claims.");
        return "redirect:/security/dashboard";
    }

    @PostMapping("/approve/{itemId}")
    @Transactional
    public String approveHandover(@PathVariable Long itemId, RedirectAttributes redirectAttrs) {
        Item item = itemRepository.findByIdForUpdate(itemId).orElse(null);
        if (item == null || item.getStatus() != ItemStatus.VERIFIED_PENDING_HANDOVER) {
            redirectAttrs.addFlashAttribute("error", "Only a currently verified claim can be completed.");
            return "redirect:/security/dashboard";
        }
        ClaimAttempt verified = attempts.findTopByItemIdAndResultOrderByAttemptTimeDesc(itemId, "VERIFIED");
        if (verified == null || !verified.getClaimant().isEnabled()) {
            redirectAttrs.addFlashAttribute("error", "The verified claimant is unavailable; ask an administrator to review the claim.");
            return "redirect:/security/dashboard";
        }
        item.setStatus(ItemStatus.CLAIMED);
        item.setPendingSince(null);
        redirectAttrs.addFlashAttribute("success", "Handover confirmed for student " + verified.getClaimant().getRollNumber() + ".");
        return "redirect:/security/dashboard";
    }
}
