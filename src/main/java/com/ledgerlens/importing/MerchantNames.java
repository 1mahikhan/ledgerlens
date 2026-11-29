package com.ledgerlens.importing;

// turns bank text like "SQ *BLUE BOTTLE COFFEE" or "CHIPOTLE 1234 NEW YORK NY" into "Blue Bottle Coffee" / "Chipotle"
public class MerchantNames {

    private static final String[] PREFIXES = {
            "DEBIT CARD PURCHASE ", "CHECKCARD ", "PURCHASE ", "POS ", "SQ *", "SQ*", "TST* ", "TST*"
    };

    public static String clean(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String name = raw.trim().toUpperCase().replaceAll("\\s+", " ");

        int desIndex = name.indexOf(" DES:");
        if (desIndex > 0) {
            name = name.substring(0, desIndex);
        }

        for (String prefix : PREFIXES) {
            if (name.startsWith(prefix)) {
                name = name.substring(prefix.length()).trim();
            }
        }

        String[] words = name.split(" ");
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            if (i == 0 && word.matches("\\d+")) {
                continue;
            }

            int starIndex = word.indexOf('*');
            if (starIndex >= 0) {
                word = word.substring(0, starIndex);
                if (!word.isEmpty()) {
                    result.append(word).append(" ");
                }
                break;
            }
            if (word.contains("#") || word.matches(".*\\d.*")) {
                break;
            }
            result.append(word).append(" ");
        }

        String cleaned = result.toString().trim();
        if (cleaned.endsWith(" STORE")) {
            cleaned = cleaned.substring(0, cleaned.length() - " STORE".length());
        }
        if (cleaned.isEmpty()) {
            return raw.trim().replaceAll("\\s+", " ");
        }
        return titleCase(cleaned);
    }

    private static String titleCase(String text) {
        String[] words = text.toLowerCase().split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (result.length() > 0) {
                result.append(" ");
            }
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }
}
