package com.billbridge.config;

import com.billbridge.service.BillLifecycleService;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Hourly housekeeping. With several app instances every instance would run this; that is harmless here
 * (the operations are idempotent) but a distributed lock (ShedLock) is the proper fix before scaling out.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {

    private static final Logger log = LoggerFactory.getLogger(SchedulingConfig.class);
    private final BillLifecycleService lifecycle;

    public SchedulingConfig(BillLifecycleService lifecycle) {
        this.lifecycle = lifecycle;
    }

    @Scheduled(cron = "0 5 * * * *", zone = "UTC")
    public void hourly() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        try {
            log.info("Expired {} overdue bills, refreshed {} priority scores",
                    lifecycle.expireOverdue(today), lifecycle.recomputePriorities(today));
        } catch (RuntimeException e) {
            log.error("Bill housekeeping failed", e);
        }
    }
}
