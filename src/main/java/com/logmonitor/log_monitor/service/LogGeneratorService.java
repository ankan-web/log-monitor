package com.logmonitor.log_monitor.service;

import java.util.Random;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.logmonitor.log_monitor.metrics.LogMetrics;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@EnableScheduling
public class LogGeneratorService {

    private final Random random = new Random();
    private final LogMetrics logMetrics;

    private final String[] users = {"alice", "bob", "carol", "dave"};
    private final String[] endpoints = {"/api/orders", "/api/users", "/api/products"};

    public LogGeneratorService(LogMetrics logMetrics) {
        this.logMetrics = logMetrics;
    }

    @Scheduled(fixedDelay = 30000)
    public void generateLog() {
        String user = users[random.nextInt(users.length)];
        String endpoint = endpoints[random.nextInt(endpoints.length)];
        int statusCode = randomStatus();
        long duration = 50 + random.nextInt(450);

        if (statusCode >= 500) {
            log.error("Request failed user={} endpoint={} status={} duration={}ms",
                user, endpoint, statusCode, duration);
            logMetrics.incrementError();
        } else if (statusCode >= 400) {
            log.warn("Client error user={} endpoint={} status={} duration={}ms",
                user, endpoint, statusCode, duration);
            logMetrics.incrementWarn();
        } else {
            log.info("Request completed user={} endpoint={} status={} duration={}ms",
                user, endpoint, statusCode, duration);
            logMetrics.incrementInfo();
        }
    }

    private int randomStatus() {
        int roll = random.nextInt(100);
        if (roll < 70) return 200;
        if (roll < 85) return 201;
        if (roll < 92) return 400;
        if (roll < 97) return 404;
        return 500;
    }
}