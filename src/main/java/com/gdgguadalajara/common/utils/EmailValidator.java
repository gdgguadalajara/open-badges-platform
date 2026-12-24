package com.gdgguadalajara.common.utils;

import java.util.Locale;
import java.util.regex.Pattern;

public final class EmailValidator {

    private static final int MAX_EMAIL_LENGTH = 254;
    private static final Pattern STRICT_EMAIL_PATTERN = Pattern.compile(
            "^[a-z0-9](?:[a-z0-9._%+-]{0,62}[a-z0-9])?@(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$");

    private EmailValidator() {
    }

    public static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isValid(String rawEmail) {
        var email = normalize(rawEmail);
        if (email.isEmpty() || email.length() > MAX_EMAIL_LENGTH)
            return false;
        if (email.contains(".."))
            return false;
        return STRICT_EMAIL_PATTERN.matcher(email).matches();
    }
}
