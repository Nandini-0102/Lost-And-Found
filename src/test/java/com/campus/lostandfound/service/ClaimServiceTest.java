package com.campus.lostandfound.service;

import com.campus.lostandfound.model.*;
import com.campus.lostandfound.repository.ClaimAttemptRepository;
import com.campus.lostandfound.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ClaimServiceTest {
    private ClaimAttemptRepository attempts;
    private ItemRepository items;
    private AppSettingsService settings;
    private ClaimService service;
    private User claimant;
    private Item item;

    @BeforeEach
    void setUp() {
        attempts = mock(ClaimAttemptRepository.class);
        items = mock(ItemRepository.class);
        settings = mock(AppSettingsService.class);
        service = new ClaimService(attempts, items, settings);
        claimant = new User();
        claimant.setId(1L);
        claimant.setRollNumber("STUDENT001");
        item = new Item();
        item.setId(12L);
        item.setReportType(ReportType.FOUND);
        item.setStatus(ItemStatus.FOUND);
        User reporter = new User();
        reporter.setId(2L);
        item.setReporter(reporter);
        for (String feature : List.of("cracked screen bottom right", "blue case", "cat sticker",
                "mountain wallpaper", "missing volume button")) {
            item.getFeatures().add(new ItemFeature(feature));
        }
        when(items.findByIdForUpdate(12L)).thenReturn(Optional.of(item));
        when(attempts.countByClaimantIdAndItemId(1L, 12L)).thenReturn(0);
        when(settings.getInt("attemptLimit", 3)).thenReturn(3);
        when(settings.getInt("requiredMatches", 4)).thenReturn(4);
    }

    @Test
    void acceptsExactMatchesAndMovesItemToPendingHandover() {
        String result = service.processClaim(claimant, 12L, List.of("cracked screen bottom right",
                "blue case", "cat sticker", "mountain wallpaper", "wrong detail"));

        assertTrue(result.contains("Verification passed"));
        assertEquals(ItemStatus.VERIFIED_PENDING_HANDOVER, item.getStatus());
        verify(attempts).save(argThat(attempt -> attempt.getMatchedFeaturesCount() == 4
                && "VERIFIED".equals(attempt.getResult())
                && attempt.getSubmittedAnswers().contains("cracked screen bottom right")));
    }

    @Test
    void rejectsContradictoryDescriptionsThatFuzzyMatchingWouldAccept() {
        String result = service.processClaim(claimant, 12L, List.of("cracked screen top left",
                "blue case", "cat sticker", "mountain wallpaper", "missing power button"));

        assertTrue(result.contains("Verification did not pass"));
        assertEquals(ItemStatus.FOUND, item.getStatus());
        verify(attempts).save(argThat(attempt -> attempt.getMatchedFeaturesCount() == 3
                && "REJECTED".equals(attempt.getResult())));
    }

    @Test
    void serializesClaimsByRefusingAnItemAlreadyPendingHandover() {
        item.setStatus(ItemStatus.VERIFIED_PENDING_HANDOVER);

        String result = service.processClaim(claimant, 12L, List.of("blue case"));

        assertEquals("This item is not available for claiming.", result);
        verify(attempts, never()).save(any());
    }
}
