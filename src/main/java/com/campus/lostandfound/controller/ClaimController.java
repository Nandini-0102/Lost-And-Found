package com.campus.lostandfound.controller;

import com.campus.lostandfound.model.*;
import com.campus.lostandfound.repository.*;
import com.campus.lostandfound.service.ClaimService;
import com.campus.lostandfound.service.AppSettingsService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

@Controller
@RequestMapping("/claims")
public class ClaimController {
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final ClaimService claimService;
    private final ClaimAttemptRepository attemptRepository;
    private final AppSettingsService settings;

    public ClaimController(ItemRepository itemRepository, UserRepository userRepository, ClaimService claimService,
                           ClaimAttemptRepository attemptRepository, AppSettingsService settings) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.claimService = claimService;
        this.attemptRepository = attemptRepository;
        this.settings = settings;
    }

    @GetMapping("/{itemId}")
    public String showClaimForm(@PathVariable Long itemId, Model model, Authentication authentication,
                                HttpServletResponse response) {
        Item item = itemRepository.findById(itemId).orElse(null);
        if (item == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            model.addAttribute("error", "That report could not be found.");
            return "error/general";
        }
        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();

        if (item.getReporter() != null && item.getReporter().getId().equals(user.getId())) {
            model.addAttribute("error", "You cannot claim an item you reported.");
            return "error/403";
        }
        if (item.getStatus() != ItemStatus.FOUND) {
            model.addAttribute("error", "This item is not available for claiming.");
            return "error/403";
        }
        if (attemptRepository.countByClaimantIdAndItemId(user.getId(), itemId)
                >= settings.getInt("attemptLimit", ClaimService.MAX_ATTEMPTS)) {
            model.addAttribute("error", "Maximum claim attempts exceeded for this item.");
            return "error/403";
        }

        model.addAttribute("item", item);
        return "claim-form";
    }

    @PostMapping("/{itemId}/submit")
    public String submitClaim(@PathVariable Long itemId, @RequestParam List<String> claimantFeatures, Authentication authentication, RedirectAttributes redirectAttrs) {
        User user = userRepository.findByRollNumber(authentication.getName()).orElseThrow();
        String result = claimService.processClaim(user, itemId, claimantFeatures);
        redirectAttrs.addFlashAttribute(result.startsWith("VERIFIED") ? "success" : "error", result);
        return "redirect:/dashboard";
    }
}
