package com.logmonitor.log_monitor.consumer;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.logmonitor.log_monitor.metrics.LogMetrics;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class LogConsumer {

    private static final String ES_URL = "http://elasticsearch:9200";
    private static final String INDEX = "logs-kafka";

    private final RestTemplate restTemplate = new RestTemplate();
    private final LogMetrics logMetrics;
    private final AtomicInteger errorCount = new AtomicInteger(0);

    public LogConsumer(LogMetrics logMetrics) {
        this.logMetrics = logMetrics;
    }

    @KafkaListener(topics = "app-logs", groupId = "log-consumer-group")
    public void consume(String message) {
        logMetrics.getLogProcessingTimer().record(() -> {
            try {
                String url = ES_URL + "/" + INDEX + "/_doc";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> entity = new HttpEntity<>(message, headers);
                restTemplate.postForEntity(url, entity, String.class);

                logMetrics.incrementKafkaProcessed();

                if (message.contains("\"level\":\"ERROR\"")) {
                    int errors = errorCount.incrementAndGet();
                    log.warn("Error count since startup: {}", errors);
                    logMetrics.incrementError();
                }

            } catch (Exception e) {
                log.error("Failed to index log to Elasticsearch", e);
            }
        });
    }

    public int getErrorCount() {
        return errorCount.get();
    }
}