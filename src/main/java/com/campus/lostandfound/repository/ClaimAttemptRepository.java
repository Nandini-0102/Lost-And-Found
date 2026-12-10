package com.campus.lostandfound.repository;
import com.campus.lostandfound.model.ClaimAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClaimAttemptRepository extends JpaRepository<ClaimAttempt, Long> {
    int countByClaimantIdAndItemId(Long claimantId, Long itemId);
    List<ClaimAttempt> findTop100ByOrderByAttemptTimeDesc();
    ClaimAttempt findTopByItemIdAndResultOrderByAttemptTimeDesc(Long itemId, String result);
    long deleteByItemId(Long itemId);
}