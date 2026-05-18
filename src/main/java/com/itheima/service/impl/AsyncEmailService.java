package com.itheima.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
@RequiredArgsConstructor
public class AsyncEmailService {

    private final EmailService emailService;

    @Async
    public CompletableFuture<Boolean> sendEmailAsync(String to, String subject, String content) {
        try {
            emailService.send(to, subject, content);
            return CompletableFuture.completedFuture(true);
        } catch (Exception e) {
            log.error("Failed to send email asynchronously", e);
            return CompletableFuture.completedFuture(false);
        }
    }
}
