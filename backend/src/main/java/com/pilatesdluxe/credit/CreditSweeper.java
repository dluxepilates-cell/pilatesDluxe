package com.pilatesdluxe.credit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// CHANGE: periodic sweep marks expired bundles so statuses stay truthful without manual refresh
@Component
@RequiredArgsConstructor
@Slf4j
public class CreditSweeper {

    private final UserPlanCreditRepository creditRepository;

    @Scheduled(cron = "${app.credit-sweep-cron:0 0 * * * *}")
    @Transactional
    public void expireStaleCredits() {
        int updated = creditRepository.markExpired(LocalDate.now());
        if (updated > 0) {
            log.info("Marked {} credit bundles as EXPIRED", updated);
        }
    }
}
