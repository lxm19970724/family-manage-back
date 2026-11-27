package com.ninja.family.service;

import org.springframework.stereotype.Component;
import java.util.concurrent.atomic.AtomicLong;

/** 前端 ID 风格：前缀 + 补零序号（如 M001 / L0007 / C0001） */
@Component
public class IdGenerator {
    private final AtomicLong seq = new AtomicLong(System.currentTimeMillis() % 100000);

    public String next(String prefix) {
        return next(prefix, 3);
    }

    public String next(String prefix, int width) {
        return String.format("%s%0" + width + "d", prefix, seq.incrementAndGet() % 1_000_000);
    }
}
