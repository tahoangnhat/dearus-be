package com.dearus.config;

import com.dearus.domain.DisconnectStatus;
import com.dearus.domain.RecoveryStatus;
import com.dearus.repository.*;
import com.dearus.repository.AppNotificationRepository;
import com.dearus.service.PhotoStorageService;
import com.dearus.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class RetentionJobs {
    private final DisconnectRequestRepository disconnects;
    private final CoupleInviteRepository invites;
    private final RecoveryRequestRepository recoveries;
    private final MemoryRepository memories;
    private final AuthSessionRepository sessions;
    private final CoupleRepository couples;
    private final PhotoRepository photos;
    private final PhotoStorageService storage;
    private final StoreService store;
    private final AppNotificationRepository notifications;

    @Scheduled(fixedDelayString = "${app.jobs.fixed-delay-ms:60000}")
    @Transactional
    public void expireAndPurge() {
        Instant now = Instant.now();
        disconnects.findAllByStatusAndExpiresAtBefore(DisconnectStatus.PENDING, now).forEach(item -> item.setStatus(DisconnectStatus.EXPIRED));
        invites.findAllByStatusAndExpiresAtBefore(com.dearus.domain.InviteStatus.ACTIVE, now).forEach(item -> item.setStatus(com.dearus.domain.InviteStatus.EXPIRED));
        recoveries.findAllByStatusAndExpiresAtBefore(RecoveryStatus.PENDING, now).forEach(item -> item.setStatus(RecoveryStatus.EXPIRED));
        memories.findAllByDeletedAtBefore(now.minusSeconds(14L * 24 * 60 * 60)).forEach(memories::delete);
        sessions.deleteAllByExpiresAtBefore(now);
        store.expireOrders(now);
        notifications.deleteAllByCreatedAtBefore(now.minusSeconds(90L * 24 * 60 * 60));
        couples.findAllByArchivedAtIsNotNullAndArchiveUntilBefore(now).forEach(couple -> {
            photos.findAllByCouple_Id(couple.getId()).forEach(storage::delete);
            couples.delete(couple);
        });
    }
}
