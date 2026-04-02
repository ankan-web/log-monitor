package com.logmonitor.log_monitor.controller;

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
        return "Hello from Log Monitor!";
    }

    @GetMapping("/warn")
    public String warn() {
        log.warn("Something looks off — warning issued");
        return "Warning logged!";
    }

    @GetMapping("/error")
    public String error() {
        log.error("Critical failure occurred",
                new RuntimeException("Something broke badly"));
        return "Error logged!";
    }
}
