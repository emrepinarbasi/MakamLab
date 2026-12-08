package com.makambox.studio.ui;

import com.makambox.studio.model.AnalysisReport;
import com.makambox.studio.model.AudioData;
import com.makambox.studio.model.PitchEvent;
import com.makambox.studio.model.PitchFrame;
import com.makambox.studio.study.FirstFourProfileSelection;
import com.makambox.studio.study.UssakSegahDirectionalStudyResult;
import com.makambox.studio.study.glissando.PitchPairGlissandoStudyResult;
import com.makambox.studio.study.hicaz.HicazAugmentedIntervalStudyResult;
import com.makambox.studio.theory.TheoryCatalog;

import java.nio.file.Path;
import java.util.List;

/** Immutable hand-off from the guided Makam workspace to report exporters. */
public record MakamStudyContext(
        Path sourcePath,
        AudioData audio,
        List<PitchFrame> frames,
        AnalysisReport report,
        List<PitchEvent> allPitchEvents,
        List<PitchEvent> targetPitchEvents,
        TheoryCatalog.Makam makam,
        MakamAnalysisMode analysisMode,
        TheoryCatalog.Note target,
        TheoryCatalog.Note lowerBoundary,
        TheoryCatalog.Note upperBoundary,
        double tonicHertz,
        String tonicMethod,
        double tonicStartSeconds,
        double tonicEndSeconds,
        double tonicConfidence,
        UssakSegahDirectionalStudyResult directionalSegahStudy,
        HicazAugmentedIntervalStudyResult hicazStudy,
        PitchPairGlissandoStudyResult glissandoStudy,
        FirstFourProfileSelection firstFourProfileSelection,
        TheoryCatalog theory, TheoryCatalog.Note directionalLower, TheoryCatalog.Note directionalUpper,
        double directionalChartStepHc
) {
    public MakamStudyContext {
        if (directionalChartStepHc != 1.0) directionalChartStepHc = .5;
        if (theory == null) theory = TheoryCatalog.loadDefault();
        frames = List.copyOf(frames);
        allPitchEvents = List.copyOf(allPitchEvents);
        targetPitchEvents = List.copyOf(targetPitchEvents);
        analysisMode = analysisMode == null ? MakamAnalysisMode.SINGLE_PITCH : analysisMode;
        tonicMethod = tonicMethod == null || tonicMethod.isBlank() ? "Belirtilmedi" : tonicMethod;
        firstFourProfileSelection = firstFourProfileSelection == null
                ? FirstFourProfileSelection.defaults() : firstFourProfileSelection;
        if (report != null && Double.isFinite(tonicHertz)
                && Double.doubleToLongBits(report.config().tonicHz())
                != Double.doubleToLongBits(tonicHertz)) {
            throw new IllegalArgumentException(
                    "Report tonic must equal the immutable analysis tonic");
        }
    }

    public MakamStudyContext(Path sourcePath, AudioData audio, List<PitchFrame> frames,
                             AnalysisReport report, List<PitchEvent> allPitchEvents, List<PitchEvent> targetPitchEvents,
                             TheoryCatalog.Makam makam, MakamAnalysisMode mode, TheoryCatalog.Note target,
                             TheoryCatalog.Note lower, TheoryCatalog.Note upper, double tonicHertz,
                             String tonicMethod, double start, double end, double confidence,
                             UssakSegahDirectionalStudyResult directional, HicazAugmentedIntervalStudyResult hicaz,
                             PitchPairGlissandoStudyResult glissando, FirstFourProfileSelection selection,
                             TheoryCatalog theory, TheoryCatalog.Note directionalLower, TheoryCatalog.Note directionalUpper) {
        this(sourcePath, audio, frames, report, allPitchEvents, targetPitchEvents, makam, mode, target,
                lower, upper, tonicHertz, tonicMethod, start, end, confidence, directional,
                hicaz, glissando, selection, theory, directionalLower, directionalUpper, .5);
    }

    public MakamStudyContext(Path sourcePath, AudioData audio, List<PitchFrame> frames,
                             AnalysisReport report, List<PitchEvent> allPitchEvents,
                             List<PitchEvent> targetPitchEvents, TheoryCatalog.Makam makam,
                             MakamAnalysisMode analysisMode, TheoryCatalog.Note target,
                             TheoryCatalog.Note lowerBoundary, TheoryCatalog.Note upperBoundary,
                             double tonicHertz, String tonicMethod,
                             double tonicStartSeconds, double tonicEndSeconds,
                             double tonicConfidence,
                             UssakSegahDirectionalStudyResult directionalSegahStudy,
                             HicazAugmentedIntervalStudyResult hicazStudy,
                             PitchPairGlissandoStudyResult glissandoStudy,
                             FirstFourProfileSelection selection) {
        this(sourcePath, audio, frames, report, allPitchEvents, targetPitchEvents,
                makam, analysisMode, target, lowerBoundary, upperBoundary,
                tonicHertz, tonicMethod, tonicStartSeconds, tonicEndSeconds,
                tonicConfidence, directionalSegahStudy, hicazStudy, glissandoStudy,
                selection, null, null, null);
    }

    /** Compatibility hand-off using the six-profile product default. */
    public MakamStudyContext(Path sourcePath, AudioData audio, List<PitchFrame> frames,
                             AnalysisReport report, List<PitchEvent> allPitchEvents,
                             List<PitchEvent> targetPitchEvents, TheoryCatalog.Makam makam,
                             MakamAnalysisMode analysisMode, TheoryCatalog.Note target,
                             TheoryCatalog.Note lowerBoundary, TheoryCatalog.Note upperBoundary,
                             double tonicHertz, String tonicMethod,
                             double tonicStartSeconds, double tonicEndSeconds,
                             double tonicConfidence,
                             UssakSegahDirectionalStudyResult directionalSegahStudy,
                             HicazAugmentedIntervalStudyResult hicazStudy,
                             PitchPairGlissandoStudyResult glissandoStudy) {
        this(sourcePath, audio, frames, report, allPitchEvents, targetPitchEvents,
                makam, analysisMode, target, lowerBoundary, upperBoundary,
                tonicHertz, tonicMethod, tonicStartSeconds, tonicEndSeconds,
                tonicConfidence, directionalSegahStudy, hicazStudy, glissandoStudy,
                FirstFourProfileSelection.defaults(), null, null, null);
    }
}
