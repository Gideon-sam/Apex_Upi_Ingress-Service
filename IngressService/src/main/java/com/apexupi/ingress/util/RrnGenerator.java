package com.apexupi.ingress.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public class RrnGenerator {

    public static String generate() {
        // Format: RRN + yyyyMMddHHmm + 6 random digits
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
        String random = String.format("%06d",
                ThreadLocalRandom.current().nextInt(999999));
        return "RRN" + timestamp + random;
    }
}
