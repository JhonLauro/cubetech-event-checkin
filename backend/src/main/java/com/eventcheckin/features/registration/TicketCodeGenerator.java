package com.eventcheckin.features.registration;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/**
 * Makes ticket codes like CDM-7K3P9QX2MA: the event prefix plus 10 random characters.
 * Ten characters from a 30-character alphabet give about 49 bits of randomness, so codes
 * cannot be guessed or typed in sequence. Look-alike characters (0/O, 1/I/L, U) are left
 * out so codes are easy to read and type at the door.
 */
@Component
public class TicketCodeGenerator {

    private static final char[] ALPHABET = "23456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
    private static final int LENGTH = 10;

    private final SecureRandom random = new SecureRandom();

    public String newCode(String eventPrefix) {
        StringBuilder code = new StringBuilder(eventPrefix).append('-');
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return code.toString();
    }
}
