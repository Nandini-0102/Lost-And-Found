package com.campus.lostandfound.service;

import com.campus.lostandfound.model.Item;
import com.campus.lostandfound.model.ItemStatus;
import com.campus.lostandfound.repository.ItemRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Component
public class PendingClaimExpiryJob {
    private final ItemRepository itemRepository;
    private final AppSettingsService settings;

    public PendingClaimExpiryJob(ItemRepository itemRepository, AppSettingsService settings) {
        this.itemRepository = itemRepository;
        this.settings = settings;
    }

    @Scheduled(fixedDelayString = "${app.pending-expiry-check-ms:900000}")
    @Transactional
    public void reopenStaleClaims() {
        int expiryDays = settings.getInt("pendingExpiryDays", 7);
        LocalDateTime cutoff = LocalDateTime.now().minusDays(expiryDays);
        for (Item item : itemRepository.findByStatusAndPendingSinceBefore(
                ItemStatus.VERIFIED_PENDING_HANDOVER, cutoff)) {
            item.setStatus(ItemStatus.FOUND);
            item.setPendingSince(null);
        }
    }
}
