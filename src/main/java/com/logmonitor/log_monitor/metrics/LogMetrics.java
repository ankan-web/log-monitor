package com.logmonitor.log_monitor.metrics;

import org.springframework.stereotype.Component;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@Component
public class LogMetrics {

    private final Counter infoCounter;
    private final Counter warnCounter;
    private final Counter errorCounter;
    private final Counter kafkaMessagesProcessed;
    private final Timer logProcessingTimer;

    public LogMetrics(MeterRegistry registry) {
        this.infoCounter = Counter.builder("logs.count")
            .tag("level", "INFO")
            .description("Total INFO logs generated")
            .register(registry);

        this.warnCounter = Counter.builder("logs.count")
            .tag("level", "WARN")
            .description("Total WARN logs generated")
            .register(registry);

        this.errorCounter = Counter.builder("logs.count")
            .tag("level", "ERROR")
            .description("Total ERROR logs generated")
            .register(registry);

        this.kafkaMessagesProcessed = Counter.builder("kafka.messages.processed")
            .description("Total messages consumed from Kafka")
            .register(registry);

        this.logProcessingTimer = Timer.builder("kafka.processing.time")
            .description("Time taken to process and index each log")
            .register(registry);
    }

    public void incrementInfo() { infoCounter.increment(); }
    public void incrementWarn() { warnCounter.increment(); }
    public void incrementError() { errorCounter.increment(); }
    public void incrementKafkaProcessed() { kafkaMessagesProcessed.increment(); }
    public Timer getLogProcessingTimer() { return logProcessingTimer; }
}