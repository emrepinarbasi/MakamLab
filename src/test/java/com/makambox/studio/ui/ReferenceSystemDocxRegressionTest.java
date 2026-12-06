package com.makambox.studio.ui;

import com.makambox.studio.analysis.AllPitchEventAnalyzer;
import com.makambox.studio.dsp.PitchTracker;
import com.makambox.studio.i18n.LocalizationService;
import com.makambox.studio.model.AnalysisConfig;
import com.makambox.studio.model.AnalysisReport;
import com.makambox.studio.model.AudioData;
import com.makambox.studio.model.PitchFrame;
import com.makambox.studio.study.FirstFourProfileSelection;
import com.makambox.studio.study.UssakSegahDirectionalAnalyzer;
import com.makambox.studio.study.glissando.GlissandoScopeMode;
import com.makambox.studio.study.glissando.PitchPairGlissandoAnalyzer;
import com.makambox.studio.study.glissando.PitchPairGlissandoRequest;
import com.makambox.studio.study.hicaz.HicazAugmentedIntervalAnalyzer;
import com.makambox.studio.theory.ReferenceSystem;
import com.makambox.studio.theory.TheoryCatalog;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;

public final class ReferenceSystemDocxRegressionTest {
    public static void main(String[] args) throws Exception {
        System.setProperty(LocalizationService.DISABLE_PREFERENCE_WRITES_PROPERTY, "true");
        var locale = LocalizationService.getInstance();
        locale.setLanguageTag("tr-TR");
        var theory = TheoryCatalog.load(ReferenceSystem.EKMELILY, false);
        var makam = theory.makams().stream().filter(m -> m.name().equals("huseynidort")).findFirst().orElseThrow();
        var audio = new AudioData("Test recording.wav", null, 22050, new float[22050]);
        var tonic = theory.tonicFor(makam);
        var target = theory.profileNote(makam, 1);
        var upper = theory.profileNote(makam, 2);
        double targetCent = theory.relativeCent(makam, target);
        double upperCent = theory.relativeCent(makam, upper);
        double hz = 220.0;
        var config = new AnalysisConfig(makam.toString(), tonic.toString(), target.toString(), hz,
                targetCent, 2, 2, 1, .10, .35, .70, .28, .75, 1, .08, .8, .68, 90, 700, 1.5, .02, 32, false);
        List<PitchFrame> frames = new ArrayList<>();
        for (int degree = 0; degree < 4; degree++) {
            double frequency = hz * Math.pow(2, theory.profileOffsets(makam)[degree] / 1200.0);
            for (int i = 0; i < 12; i++) frames.add(new PitchFrame(frames.size() * .02, frequency,
                    PitchTracker.hertzToCent(frequency), .98, .1));
        }
        var events = new AllPitchEventAnalyzer().analyze(frames, config, theory, makam);
        var report = new AnalysisReport(audio, config, frames, List.of(), List.of(), ZonedDateTime.now());
        var directional = new UssakSegahDirectionalAnalyzer().analyze(frames, events, config, theory, makam, hz);
        var augmented = new HicazAugmentedIntervalAnalyzer().analyze(events, hz, audio,
                List.of(0.0, targetCent, upperCent, theory.relativeCent(makam, theory.profileNote(makam, 3))));
        var glissando = new PitchPairGlissandoAnalyzer().analyze(frames,
                PitchPairGlissandoRequest.academicDefaults(makam.toString(), hz, tonic.toString(),
                        0, upper.toString(), upperCent, GlissandoScopeMode.OPEN_INTERVAL));
        Path directory = Files.createTempDirectory("makamlab-reference-reports-");
        for (MakamAnalysisMode mode : MakamAnalysisMode.values()) {
            var context = new MakamStudyContext(Path.of("Test recording.wav"), audio, frames, report,
                    events, List.of(), makam, mode, target, tonic, upper, hz, "Test", .02,
                    .18, .98, directional, augmented, glissando, FirstFourProfileSelection.defaults(), theory,
                    tonic, upper);
            Path path = directory.resolve(mode.name() + ".docx");
            new MakamDocxReportHandler().writeReport(context, path);
            try (ZipFile zip = new ZipFile(path.toFile())) {
                String xml = new String(zip.getInputStream(zip.getEntry("word/document.xml")).readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8);
                if (!xml.contains("THM (Ekmelily) 17 - 17 Perdeli") || !xml.contains("Hüseynî 4")) {
                    throw new AssertionError("Incorrect report attribution for " + mode);
                }
                if (mode == MakamAnalysisMode.HICAZ_AUGMENTED_INTERVAL &&
                        (xml.contains("12 Hc AEU") || !xml.contains("135,849"))) {
                    throw new AssertionError("The Ekmelily 2↔3 reference was not propagated");
                }
            }
        }
        System.out.println("REFERENCE_SYSTEM_DOCX_REGRESSION_OK " + directory);
    }
}
