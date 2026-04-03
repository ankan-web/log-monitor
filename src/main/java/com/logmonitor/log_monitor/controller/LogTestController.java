package com.logmonitor.log_monitor.controller;

import org.slf4j.MDC;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api")
public class LogTestController {

    @GetMapping("/hello")
    public String hello() {
        log.info("Hello endpoint hit");
        return "Hello! traceId: " + MDC.get("traceId");
    }

    @GetMapping("/warn")
    public String warn() {
        log.warn("This is a warning log",
            new RuntimeException("something looks off"));
        return "Warning logged! traceId: " + MDC.get("traceId");
    }

    @GetMapping("/error")
    public String error() {
        log.error("Critical error occurred",
            new RuntimeException("something broke badly"));
        return "Error logged! traceId: " + MDC.get("traceId");
    }
}