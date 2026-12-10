package com.campus.lostandfound.service;

import com.campus.lostandfound.model.*;
import com.campus.lostandfound.repository.ClaimAttemptRepository;
import com.campus.lostandfound.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ClaimService {
    public static final int MAX_ATTEMPTS = 3;
    private static final Pattern SEPARATORS = Pattern.compile("[^a-z0-9]+");

    private final ClaimAttemptRepository attemptRepository;
    private final ItemRepository itemRepository;
    private final AppSettingsService settings;

    public ClaimService(ClaimAttemptRepository attemptRepository, ItemRepository itemRepository,
                       AppSettingsService settings) {
        this.attemptRepository = attemptRepository;
        this.itemRepository = itemRepository;
        this.settings = settings;
    }

    @Transactional
    public String processClaim(User claimant, Long itemId, List<String> claimantFeatures) {
        Item item = itemRepository.findByIdForUpdate(itemId).orElse(null);
        if (item == null) return "This item is no longer available.";
        if (item.getStatus() != ItemStatus.FOUND) return "This item is not available for claiming.";
        if (item.getReporter() != null && item.getReporter().getId().equals(claimant.getId())) {
            return "You cannot claim an item you reported.";
        }

        int attemptLimit = settings.getInt("attemptLimit", MAX_ATTEMPTS);
        int requiredMatches = settings.getInt("requiredMatches", 4);
        int usedAttempts = attemptRepository.countByClaimantIdAndItemId(claimant.getId(), itemId);
        if (usedAttempts >= attemptLimit) return "No claim attempts remain for this item.";

        List<String> normalizedAnswers = new ArrayList<>();
        if (claimantFeatures != null) {
            claimantFeatures.stream().limit(5).map(this::normalize)
                    .filter(answer -> !answer.isBlank()).forEach(normalizedAnswers::add);
        }

        List<String> finderFeatures = item.getFeatures().stream()
                .map(feature -> normalize(feature.getFeatureText()))
                .filter(feature -> !feature.isBlank()).collect(Collectors.toCollection(ArrayList::new));

        int matchCount = 0;
        for (String answer : normalizedAnswers) {
            int exactIndex = finderFeatures.indexOf(answer);
            if (exactIndex >= 0) {
                matchCount++;
                finderFeatures.remove(exactIndex);
            }
        }

        ClaimAttempt attempt = new ClaimAttempt();
        attempt.setClaimant(claimant);
        attempt.setItem(item);
        attempt.setMatchedFeaturesCount(matchCount);
        attempt.setSubmittedAnswers(String.join("\n", claimantFeatures == null
                ? List.of()
                : claimantFeatures.stream().limit(5).map(answer -> answer == null ? "" : answer.trim()).toList()));

        if (matchCount >= requiredMatches) {
            item.setStatus(ItemStatus.VERIFIED_PENDING_HANDOVER);
            item.setPendingSince(LocalDateTime.now());
            attempt.setResult("VERIFIED");
            attemptRepository.save(attempt);
            return "Verification passed. Bring your student ID to the security desk for in-person ownership verification.";
        }

        attempt.setResult("REJECTED");
        attemptRepository.save(attempt);
        int attemptsLeft = Math.max(0, attemptLimit - usedAttempts - 1);
        return "Verification did not pass. Answers must exactly match the details you know. Attempts left: " + attemptsLeft;
    }

    private String normalize(String value) {
        if (value == null) return "";
        return SEPARATORS.matcher(value.toLowerCase(Locale.ROOT).trim())
                .replaceAll(" ").trim().replaceAll("\\s+", " ");
    }
}
