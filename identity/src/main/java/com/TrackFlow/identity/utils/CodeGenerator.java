package com.TrackFlow.identity.utils;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/** 6-digit codes sent by email. */
@Component
public class CodeGenerator {

    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }
}
