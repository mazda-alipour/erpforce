// TextNormalizer: Persian/Arabic character and digit normalization for imported text.
package com.erp.integration.normalize;

public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String input) {
        if (input == null) {
            return null;
        }
        String value = input;
        value = value.replace('\u06F0', '0').replace('\u06F1', '1').replace('\u06F2', '2')
                .replace('\u06F3', '3').replace('\u06F4', '4').replace('\u06F5', '5')
                .replace('\u06F6', '6').replace('\u06F7', '7').replace('\u06F8', '8')
                .replace('\u06F9', '9');
        value = value.replace('\u0660', '0').replace('\u0661', '1').replace('\u0662', '2')
                .replace('\u0663', '3').replace('\u0664', '4').replace('\u0665', '5')
                .replace('\u0666', '6').replace('\u0667', '7').replace('\u0668', '8')
                .replace('\u0669', '9');
        value = value.replace('\u064A', '\u06CC')
                .replace('\u0643', '\u06A9')
                .replace('\u0629', '\u0647');
        value = value.replace('\u200C', ' ')
                .replace('\u200F', ' ')
                .replace('\u200E', ' ');
        value = value.replace('\u060C', ',')
                .replace('\u066B', '.')
                .replace('\u066C', ',');
        return value.trim();
    }
}
