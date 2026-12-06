package com.makambox.studio.study;

import com.makambox.studio.analysis.AllPitchEventAnalyzer;
import com.makambox.studio.dsp.PitchTracker;
import com.makambox.studio.model.AnalysisConfig;
import com.makambox.studio.model.PitchFrame;
import com.makambox.studio.study.hicaz.HicazAugmentedIntervalAnalyzer;
import com.makambox.studio.study.hicaz.HicazTetrachordDegree;
import com.makambox.studio.theory.ReferenceSystem;
import com.makambox.studio.theory.TheoryCatalog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ReferenceSystemRegressionTest {
    public static void main(String[] args) {
        final double tonic = 220;
        int[] validCounts = {9, 11, 9, 12, 10, 10};
        ReferenceSystem[] systems = ReferenceSystem.values();
        for (int i = 1; i < systems.length; i++) {
            ReferenceSystem system = systems[i];
            TheoryCatalog catalog = TheoryCatalog.load(system, false);
            check(catalog.makams().size() == validCounts[i - 1], "Invalid profile inventory in " + system);
            for (var makam : catalog.makams()) {
                var offsets = catalog.profileOffsets(makam);
                for (int degree = 0; degree < offsets.length; degree++) {
                    close(catalog.relativeCent(makam, catalog.profileNote(makam, degree)), offsets[degree],
                            "Wrong pitch in " + system + " / " + makam);
                }
                List<PitchFrame> frames = new ArrayList<>();
                for (int degree = 0; degree < 4; degree++) {
                    double hz = tonic * Math.pow(2, offsets[degree] / 1200.0);
                    for (int j = 0; j < 12; j++) {
                        frames.add(new PitchFrame(frames.size() * .02, hz,
                                PitchTracker.hertzToCent(hz), .98, .1));
                    }
                }
                var config = new AnalysisConfig(makam.toString(), catalog.tonicFor(makam).toString(),
                        catalog.directionalTarget(makam).toString(), tonic, offsets[1],
                        2, 2, 1, .10, .35, .70, .28, .75, 1,
                        .08, .8, .68, 90, 700, 1.5, .02, 32, false);
                var engine = new AllPitchEventAnalyzer();
                var events = engine.analyze(frames, config, catalog, makam);
                check(!events.isEmpty(), "The pitch engine produced no events for " + makam);
                check(!engine.analyzePitchClasses(frames, config, catalog, makam).isEmpty(),
                        "The interval engine produced no events for " + makam);
                var directional = new UssakSegahDirectionalAnalyzer().analyze(frames, events,
                        config, catalog, makam, tonic);
                close(directional.theoreticalSegahCent(), offsets[1], "Wrong directional reference");
                var reference = Arrays.stream(offsets, 0, 4).boxed().toList();
                var augmented = new HicazAugmentedIntervalAnalyzer().analyze(events, tonic, null, reference);
                close(augmented.referenceCent(HicazTetrachordDegree.DEGREE_3), offsets[2],
                        "Wrong augmented interval degree");
                var comparison = new MakamProfileComparator().compare(events, tonic, makam.name(), system.id());
                check(!comparison.candidates().isEmpty(), "Missing first-four profiles for " + system);
            }
        }
        var aeu = ReferenceSystem.tuningSystems().get(ReferenceSystem.AEU.id());
        var selected = FirstFourProfileSelection.ofOptionalDisplayNames(List.of("Hüseynî 4 (Ekmelily)"));
        var rows = FirstFourProfileReferenceCatalog.references(aeu, selected);
        check(rows.size() == 6, "An optional Ekmelily row must be added to the five AEU rows");
        close(rows.getLast().hcPositions().get(1), 7, "Wrong Hüseynî 4 second position");
        close(rows.getLast().hcPositions().get(3), 22, "Wrong Hüseynî 4 fourth position");
        System.out.println("REFERENCE_SYSTEM_REGRESSION_OK");
    }

    private static void close(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 1e-7, message + ": " + actual + " != " + expected);
    }

    private static void check(boolean accepted, String message) {
        if (!accepted) throw new AssertionError(message);
    }
}
