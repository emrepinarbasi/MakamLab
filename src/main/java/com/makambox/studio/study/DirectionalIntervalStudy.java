package com.makambox.studio.study;

import com.makambox.studio.dsp.PitchTracker;
import com.makambox.studio.model.AnalysisConfig;
import com.makambox.studio.model.MelodicDirection;
import com.makambox.studio.model.PitchEvent;
import com.makambox.studio.theory.TheoryCatalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Directional statistics for physical pitch events inside a user-selected inclusive interval. */
public record DirectionalIntervalStudy(String lower, String upper, double lowerHertz,
                                       double upperHertz, double tonicHertz, List<Center> centers, List<Event> events) {
    public static final double MATCH_TOLERANCE_HC = 0.5;
    private static final double EDGE_EPSILON_CENT = 1e-7;

    public DirectionalIntervalStudy {
        centers = List.copyOf(centers);
        events = List.copyOf(events);
    }

    public enum Category { MAKAM, SYSTEM, OUTSIDE }

    public record Event(PitchEvent source, Center center, double referenceHertz,
                        double measuredHertz, double deviationCent) {
        public String reference() { return center.name(); }
        public double start() { return source.occurrence().startSeconds(); }
        public double end() { return source.occurrence().endSeconds(); }
        public double seconds() { return end() - start(); }
        public MelodicDirection direction() { return source.occurrence().direction(); }
        public double deviationHertz() { return measuredHertz - referenceHertz; }
        public double deviationHc() { return deviationCent / AnalysisConfig.COMMA_CENT; }
        public boolean matchesTheory() { return category() != Category.OUTSIDE; }
        public Category category() {
            return Math.abs(deviationHc()) > MATCH_TOLERANCE_HC + EDGE_EPSILON_CENT
                    ? Category.OUTSIDE : center.category();
        }
    }

    public record Center(String name, double cents, Category category) {
        public double hc() { return cents / AnalysisConfig.COMMA_CENT; }
    }

    public static DirectionalIntervalStudy analyze(List<PitchEvent> source, double tonic,
                                                     TheoryCatalog theory, TheoryCatalog.Makam makam,
                                                     TheoryCatalog.Note first, TheoryCatalog.Note second) {
        if (!Double.isFinite(tonic) || tonic <= 0) throw new IllegalArgumentException("Invalid tonic");
        double a = theory.relativeCent(makam, first), b = theory.relativeCent(makam, second);
        double low = Math.min(a, b), high = Math.max(a, b);
        if (high - low <= EDGE_EPSILON_CENT) throw new IllegalArgumentException("Identical interval bounds");
        var notes = theory.notesForPitchAnalysis(makam);
        List<Center> centers = new ArrayList<>();
        double[] offsets = theory.profileOffsets(makam);
        if (offsets == null) offsets = new double[0];
        for (double offset : offsets) {
            int start = (int) Math.floor((low - offset) / 1200);
            int end = (int) Math.ceil((high - offset) / 1200);
            for (int octave = start; octave <= end; octave++) {
                double position = offset + octave * 1200;
                TheoryCatalog.Note nearest = notes.stream().min(Comparator.comparingDouble(note ->
                        Math.abs(theory.relativeCent(makam, note) - position))).orElseThrow();
                String name = Math.abs(theory.relativeCent(makam, nearest) - position) < 2
                        ? nearest.toString() : String.format(java.util.Locale.ROOT, "%+.2f C", position);
                centers.add(new Center(name, position, Category.MAKAM));
            }
        }
        if (theory.system() == com.makambox.studio.theory.ReferenceSystem.AEU) {
            for (var note : notes) addSystemCenter(centers, note.toString(),
                    theory.relativeCent(makam, note), low, high);
        } else {
            for (var profile : theory.makams()) {
                if (profile.equals(makam)) continue;
                for (var note : theory.notesForPitchAnalysis(profile)) {
                    double position = theory.relativeCent(profile, note);
                    addSystemCenter(centers, note.toString(), position, low, high);
                }
            }
        }
        double tonicCent = PitchTracker.hertzToCent(tonic);
        List<Event> events = new ArrayList<>();
        for (PitchEvent event : source) {
            double observed = event.occurrence().observedCent();
            double relative = observed - tonicCent;
            if (!(relative >= low - EDGE_EPSILON_CENT && relative <= high + EDGE_EPSILON_CENT)) continue;
            Center reference = centers.stream().min(Comparator.comparingDouble(center ->
                    Math.abs(center.cents() - relative))).orElseThrow();
            events.add(new Event(event, reference, frequency(tonic, reference.cents()),
                    PitchTracker.centToHertz(observed), relative - reference.cents()));
        }
        events.sort(Comparator.comparingDouble(Event::start));
        return new DirectionalIntervalStudy(a < b ? first.toString() : second.toString(),
                a < b ? second.toString() : first.toString(), frequency(tonic, low),
                frequency(tonic, high), tonic, centers, events);
    }

    private static void addSystemCenter(List<Center> centers, String name, double position,
                                        double low, double high) {
        double margin = MATCH_TOLERANCE_HC * AnalysisConfig.COMMA_CENT;
        if (position < low - margin || position > high + margin) return;
        boolean duplicate = centers.stream().anyMatch(center -> Math.abs(center.cents() - position) < .02);
        if (!duplicate) centers.add(new Center(name, position, Category.SYSTEM));
    }

    private static double frequency(double tonic, double cents) {
        return tonic * Math.pow(2, cents / 1200);
    }
}
