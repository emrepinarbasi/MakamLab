package com.makambox.studio.theory;

import com.makambox.studio.legacy.TuningSystemCatalog;
import com.makambox.studio.model.AnalysisConfig;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public enum ReferenceSystem {
    AEU("Arel_Ezgi_Uzdilek", "Arel–Ezgi–Uzdilek (53 Hc)"),
    KARADENIZ("Karadeniz_41", "Karadeniz 41"),
    YARMAN_21("Yarman_21", "Yarman 21"),
    YARMAN_24("Yarman_24", "Yarman 24"),
    YARMAN_79("Yarman_79", "Yarman 79"),
    YAVUZOGLU("Yavuzoglu_48", "Yavuzoğlu 48"),
    EKMELILY("Ekmelily_THM_17", "THM (Ekmelily) 17 - 17 Perdeli");

    private final String id;
    private final String label;

    ReferenceSystem(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public String id() { return id; }
    @Override public String toString() { return label; }

    public record EkmelilyProfile(String name, List<String> pitches, List<Double> cents) { }

    public static Map<String, EkmelilyProfile> ekmelilyProfiles() { return Data.EKMELILY_PROFILES; }

    public static Map<String, TuningSystemCatalog.SystemData> tuningSystems() { return Data.SYSTEMS; }

    public static boolean usable(double[] values) {
        if (values.length < 4 || values[0] != 0.0) return false;
        for (int i = 1; i < values.length; i++) {
            if (!Double.isFinite(values[i]) || values[i] <= values[i - 1]) return false;
        }
        return true;
    }

    private static final class Data {
        private static final Map<String, EkmelilyProfile> EKMELILY_PROFILES = readProfiles();
        private static final Map<String, TuningSystemCatalog.SystemData> SYSTEMS = loadSystems();

        private static Map<String, EkmelilyProfile> readProfiles() {
            Map<String, EkmelilyProfile> profiles = new LinkedHashMap<>();
            var input = Objects.requireNonNull(ReferenceSystem.class
                    .getResourceAsStream("/theory/ekmelily-thm17.tsv"));
            try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] columns = line.split("\t");
                    var cents = Arrays.stream(columns[3].split(","))
                            .map(s -> Double.parseDouble(s) * AnalysisConfig.COMMA_CENT).toList();
                    profiles.put(columns[0], new EkmelilyProfile(columns[1],
                            List.of(columns[2].split(",")), cents));
                }
            } catch (IOException error) {
                throw new IllegalStateException("Ekmelily profiles", error);
            }
            return java.util.Collections.unmodifiableMap(profiles);
        }

        private static Map<String, TuningSystemCatalog.SystemData> loadSystems() {
            var systems = new TuningSystemCatalog().loadBuiltIns();
            Map<String, double[]> intervals = new LinkedHashMap<>();
            EKMELILY_PROFILES.forEach((key, profile) -> intervals.put(key,
                    profile.cents().stream().mapToDouble(Double::doubleValue).toArray()));
            systems.put(EKMELILY.id(), new TuningSystemCatalog.SystemData(EKMELILY.id(), intervals));
            return Map.copyOf(systems);
        }
    }
}
