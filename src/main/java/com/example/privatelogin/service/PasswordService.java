package com.example.privatelogin.service;

import org.springframework.stereotype.Service;
import java.security.SecureRandom;

@Service
public class PasswordService {
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SPECIAL = "!@#$%^&*()-_=+[]{};:,.?";
    private static final String ALL = UPPER + LOWER + DIGITS + SPECIAL;
    private static final SecureRandom RAND = new SecureRandom();

    public String generate(int length) {
        if (length < 8) length = 8;
        StringBuilder sb = new StringBuilder(length);
        // ensure at least one from each set
        sb.append(UPPER.charAt(RAND.nextInt(UPPER.length())));
        sb.append(LOWER.charAt(RAND.nextInt(LOWER.length())));
        sb.append(DIGITS.charAt(RAND.nextInt(DIGITS.length())));
        sb.append(SPECIAL.charAt(RAND.nextInt(SPECIAL.length())));
        for (int i = 4; i < length; i++) {
            sb.append(ALL.charAt(RAND.nextInt(ALL.length())));
        }
        // shuffle
        char[] arr = sb.toString().toCharArray();
        for (int i = arr.length - 1; i > 0; i--) {
            int j = RAND.nextInt(i + 1);
            char tmp = arr[i];
            arr[i] = arr[j];
            arr[j] = tmp;
        }
        return new String(arr);
    }
}
