package com.ninelives.safepaws.model;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The 41 counties of Romania and Bucharest. A county typed without diacritics or in another case
 * ("iasi", "BISTRITA-NASAUD") is recognized and saved with its official spelling.
 */
public final class RomanianCounties {

    public static final List<String> ALL = List.of(
            "Alba", "Arad", "Argeș", "Bacău", "Bihor", "Bistrița-Năsăud", "Botoșani", "Brașov", "Brăila",
            "București", "Buzău", "Caraș-Severin", "Călărași", "Cluj", "Constanța", "Covasna", "Dâmbovița",
            "Dolj", "Galați", "Giurgiu", "Gorj", "Harghita", "Hunedoara", "Ialomița", "Iași", "Ilfov",
            "Maramureș", "Mehedinți", "Mureș", "Neamț", "Olt", "Prahova", "Sălaj", "Satu Mare", "Sibiu",
            "Suceava", "Teleorman", "Timiș", "Tulcea", "Vâlcea", "Vaslui", "Vrancea");

    private static final Map<String, String> BY_KEY = ALL.stream()
            .collect(Collectors.toUnmodifiableMap(RomanianCounties::key, Function.identity()));

    private RomanianCounties() {
    }

    /**
     * The official spelling of the county, or empty when it is not a Romanian county.
     */
    public static Optional<String> officialName(String county) {
        return county == null ? Optional.empty() : Optional.ofNullable(BY_KEY.get(key(county)));
    }

    /**
     * Lowercase, without diacritics (also the old "ş"/"ţ" with cedilla) and spaces at the ends.
     */
    private static String key(String county) {
        String withoutMarks = Normalizer.normalize(county.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return withoutMarks.toLowerCase(Locale.ROOT);
    }
}
