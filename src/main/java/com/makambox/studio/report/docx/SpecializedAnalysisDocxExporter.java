package com.makambox.studio.report.docx;

import com.makambox.studio.model.MelodicDirection;
import com.makambox.studio.model.PitchFrame;
import com.makambox.studio.study.DirectionalIntervalStudy;
import com.makambox.studio.model.AnalysisConfig;
import com.makambox.studio.study.glissando.GlissandoDirection;
import com.makambox.studio.study.glissando.PitchPairGlissandoEvent;
import com.makambox.studio.study.glissando.PitchPairGlissandoStatistics;
import com.makambox.studio.study.glissando.PitchPairGlissandoStudyResult;
import com.makambox.studio.study.hicaz.HicazAugmentedIntervalMeasurement;
import com.makambox.studio.study.hicaz.HicazAugmentedIntervalStudyResult;
import com.makambox.studio.study.hicaz.HicazDegreeEvent;
import com.makambox.studio.theory.ReferenceSystem;
import com.makambox.studio.study.hicaz.HicazDegreeStatistics;
import com.makambox.studio.study.hicaz.HicazIntervalStatistics;
import com.makambox.studio.study.hicaz.HicazPhrase;
import com.makambox.studio.study.hicaz.HicazPhraseDirection;
import com.makambox.studio.study.hicaz.HicazTetrachordDegree;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.Document;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.TableRowAlign;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTBorder;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTShd;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblBorders;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STBorder;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Editable academic Word reports for the Hicaz augmented-interval and selected-pair
 * glissando modules.  Tables remain native Word content; only charts are embedded PNG.
 */
public final class SpecializedAnalysisDocxExporter {
    private static final String FONT = "Arial";
    private static final String INK = "1D2735";
    private static final String MUTED = "5B6F86";
    private static final String CRIMSON = "A91632";
    private static final String PALE_CRIMSON = "F8E7EA";
    private static final String PALE_BLUE = "E9F1FA";
    private static final String HEADER = "E2E8EF";
    private static final String BORDER = "C9D2DB";

    public void exportHicaz(SpecializedAnalysisMetadata metadata,
                            HicazAugmentedIntervalStudyResult result,
                            Path requestedPath) throws IOException {
        if (metadata == null || result == null) throw new IllegalArgumentException(t(
                "report.dataRequired", "Report data is required", "Rapor verisi gerekli"));
        write(requestedPath, document -> {
            String title = t("result.hicaz.title", "Augmented Interval Analysis", "Artık Aralık Analizi");
            configure(document, title);
            cover(document, title, metadata, true, metadata.referenceSystem() != ReferenceSystem.AEU
                    ? t("report.augmented.profilePurpose", "Directional analysis of the first four positions in the selected profile",
                        "Seçili profilin ilk dört perde konumunun yönsel analizi")
                    : t("report.hicaz.purpose",
                    "Directional analysis of the augmented interval between degrees 2 and 3 of the Hicaz tetrachord and the intonation deviations of degrees 2, 3 and 4",
                    "Hicaz dörtlüsünün 2. ve 3. dereceleri arasındaki artık aralık ile 2., 3. ve 4. derece icra sapmalarının yönlere göre incelenmesi"));
            terminology(document);
            hicazTheory(document, metadata, result);
            hicazSummary(document, result, metadata.referenceSystem());
            hicazSequenceTables(document, result, metadata.referenceSystem());
            hicazComparisons(document, result, metadata.referenceSystem());
            hicazDirectionSection(document, result, metadata.referenceSystem(), HicazPhraseDirection.ASCENDING);
            hicazDirectionSection(document, result, metadata.referenceSystem(), HicazPhraseDirection.DESCENDING);
            hicazPhrases(document, result, metadata.referenceSystem());
            hicazEvents(document, result);
            methodAndLimits(document, List.of(
                    metadata.referenceSystem() != ReferenceSystem.AEU ? t("report.augmented.profileMethod",
                        "The reference uses the first four stored positions of the selected profile. The width of the direct 2↔3 transition is compared with the distance between those two reference positions.",
                        "İlk dört kayıtlı perde konumu referans alınır. Doğrudan 2↔3 geçişinin genişliği, bu iki kuramsal konumun uzaklığıyla karşılaştırılır.")
                    : t("report.hicaz.method.reference", "The AEU Hicaz comparison profile uses 0, 5, 17 and 22 Hc relative to the confirmed reference frequency.", "AEU Hicaz karşılaştırma profili, onaylanan referans frekansına göre 0, 5, 17 ve 22 Hc konumlarını kullanır."),
                    t("report.hicaz.method.paths", "Ascending and descending phrases were built only from degree paths that are ordered in time and move in one direction. Short subpaths within a longer phrase were not counted separately.", "Çıkıcı ve inici cümleler yalnız zaman içinde sıralı ve tek yönde ilerleyen derece yollarından oluşturulmuştur. Bir uzun cümle içindeki kısa alt yollar ayrıca sayılmamıştır."),
                    t("report.hicaz.method.interval", "The augmented interval was measured only in an actual 2→3 or 3→2 transition. Leaps such as 1→3 do not substitute for an augmented-interval measurement.", "Artık aralık yalnız gerçek 2→3 veya 3→2 geçişinde ölçülmüştür. 1→3 gibi atlamalar artık aralık ölçümü yerine geçmez."),
                    t("report.method.auditConfidence", "Candidates in the 35–65 percent confidence range were retained in the audit table but excluded from the primary means and medians.", "Yüzde 35–65 güven aralığındaki adaylar silinmemiş, denetim tablosunda korunmuş; ana ortalama ve medyanlara katılmamıştır.")),
                    List.of(
                            t("report.limit.dominantF0", "Results describe the dominant melodic F0 track in the selected channel and must not be interpreted as the independent result of one performer in a polyphonic recording.", "Sonuçlar seçilen kanaldaki baskın melodik F0 izine aittir. Çok sesli kayıtta tek bir icracının bağımsız sonucu olarak yorumlanmamalıdır."),
                            t("report.limit.smallSample", "Direction groups with few events are descriptive and must not be generalized to a broader performance tradition.", "Az sayıda olay içeren yön grupları betimseldir; geniş bir icra geleneğine genellenmemelidir."),
                            t("report.limit.context", "A positive or negative deviation does not by itself indicate an incorrect performance; it must be evaluated together with style, melodic development and context.", "Pozitif veya negatif sapma, tek başına yanlış icra anlamına gelmez; tavır, seyir ve bağlamla birlikte değerlendirilmelidir.")));
        });
    }

    public void exportGlissando(SpecializedAnalysisMetadata metadata,
                                PitchPairGlissandoStudyResult result,
                                Path requestedPath) throws IOException {
        if (metadata == null || result == null) throw new IllegalArgumentException(t(
                "report.dataRequired", "Report data is required", "Rapor verisi gerekli"));
        String pair = result.request().lowerPitchName() + "–" + result.request().upperPitchName();
        write(requestedPath, document -> {
            String title = pair + " " + t("result.glissando.title", "Glissando/Portamento Analysis", "Glisendo/Portamento Analizi");
            configure(document, title);
            cover(document, title, metadata, false, t("report.glissando.purpose",
                    "Start, end, span, duration, speed and reversal characteristics of ascending and descending slides between the two selected pitches",
                    "Seçilen iki perde arasındaki çıkıcı ve inici kaymaların başlangıç, bitiş, genişlik, süre, hız ve geri dönüş özellikleri"));
            terminology(document);
            glissandoTheory(document, result);
            glissandoSummary(document, result);
            glissandoDirectionSection(document, result, GlissandoDirection.ASCENDING);
            glissandoDirectionSection(document, result, GlissandoDirection.DESCENDING);
            glissandoEvents(document, result);
            methodAndLimits(document, List.of(
                    t("report.glissando.method.continuous", "Each event was sought as a continuous F0 movement between the selected lower and upper pitches.", "Her olay, seçilen alt ve üst perde arasındaki kesintisiz F0 hareketi olarak aranmıştır."),
                    t("report.glissando.method.directions", "Ascending and descending events were calculated separately. A brief reverse movement does not remove the event; its shape is additionally labelled as returning or mixed.", "Çıkıcı ve inici olaylar ayrı hesaplanmıştır. Kaymanın içinde kısa bir ters hareket bulunması olayı silmez; biçim 'geri dönüşlü' veya 'karma' olarak ayrıca belirtilir."),
                    t("report.glissando.method.endpoints", "Start and end values are reported in C and Hc relative to the tonic, and also as deviations from the theoretical endpoints.", "Başlangıç ve bitiş değerleri karar frekansına göre C ve Hc cinsinden, ayrıca kuramsal uç noktalara göre sapma olarak verilmiştir."),
                    t("report.method.auditEvents", "Candidates that do not meet the primary statistical criteria but remain worthy of inspection are retained in the audit-events section.", "Ana istatistik koşullarını karşılamayan fakat incelemeye değer adaylar denetim olayları bölümünde korunmuştur.")),
                    List.of(
                            t("report.glissando.limit.monophonic", "Glissando/Portamento analysis assumes one continuous dominant melodic F0; simultaneous sounds may disturb the F0 track.", "Glisendo/Portamento analizi sürekli ve tek baskın melodik F0 varsayar; eşzamanlı sesler F0 izini bozabilir."),
                            t("report.glissando.limit.endpoints", "When endpoint contact is required, movements without sufficiently stable contact at both selected pitches are excluded from the primary statistics.", "Uç temasları zorunlu modda, seçilen iki perdede yeterince kararlı temas bulunmayan hareketler ana istatistiğe alınmaz."),
                            t("report.glissando.limit.speed", "Speed in C/s and Hc/s describes the slope of pitch movement; it does not directly measure the performer's physical movement speed.", "Hız, C/sn ve Hc/sn olarak perde hareketinin eğimini açıklar; icracının fiziksel hareket hızını doğrudan ölçmez.")));
        });
    }

    public void exportDirectionalInterval(SpecializedAnalysisMetadata metadata,
                                          DirectionalIntervalStudy study, List<PitchFrame> frames, double chartStep, Path path) throws IOException {
        write(path, document -> {
            String title = t("module.directional", "Ascending–Descending Pitch Analysis", "İnici–Çıkıcı Perde Analizi");
            configure(document, title);
            cover(document, title, metadata, false, t("report.directional.intervalPurpose",
                    "Direction, duration and pitch deviations within the selected pitch interval",
                    "Seçilen perde aralığında olayların yönü, süresi ve kuramsal farkları"), true);
            heading(document, t("report.directional.intervalScope", "Selected pitch interval", "Seçilen perde aralığı"), 1);
            table(document, new String[]{t("report.measure", "Measure", "Ölçüt"), t("report.value", "Value", "Değer")},
                    List.of(row(t("report.hicaz.tonicSelection", "Confirmed selection window", "Onaylanan karar bölgesi"), metadata.tonicEvidence() != null
                                            && finite(metadata.tonicEvidence().startSeconds()) && finite(metadata.tonicEvidence().endSeconds())
                                    ? timeRange(metadata.tonicEvidence().startSeconds(), metadata.tonicEvidence().endSeconds()) : "—"),
                            row(t("report.directional.intervalScope", "Selected pitch interval", "Seçilen perde aralığı"),
                                    study.lower() + " (" + number(study.lowerHertz(), 3) + " Hz) ≤ F0 ≤ "
                                            + study.upper() + " (" + number(study.upperHertz(), 3) + " Hz)")));
            paragraph(document, t("report.directional.criteria",
                    "Both boundaries are included. Events are selected by their measured pitch in the physical register anchored by the confirmed tonic. A pitch within ±0.5 Hc of its nearest centre is assigned to that makam or system pitch. Measured frequencies are retained. Hz, Hc and cent differences are measured minus theoretical. Hc uses 53 equal parts per octave as a reporting unit.",
                    "İki sınır dahildir. Olaylar onaylanan kararın belirlediği fiziksel ses bölgesinde ölçülen perdelerine göre seçilir. En yakın merkeze ±0,5 Hc uzaklıktaki ölçüm, merkezin makam veya ses sistemi sınıfına girer. Ölçülen frekanslar korunur. Hz, Hc ve cent farkı ölçülen değerden kuramsal değer çıkarılarak bulunur. Hc, oktavı 53 eşit parçaya bölen raporlama birimidir."));
            paragraph(document, t("report.directional.contextMethod",
                    "Direction describes the local melodic approach and departure. The level or mixed group also includes turning events and events with no supported directional context.",
                    "Yön, perdeye geliş ve perdeden ayrılışın yerel melodik bağlamına göre belirlenir. Durağan / karma grubu dönüş olaylarını ve yönü destekleyecek bağlamı bulunmayan olayları da kapsar."));
            List<String[]> summary = new ArrayList<>();
            for (var direction : List.of(MelodicDirection.ASCENDING, MelodicDirection.DESCENDING, MelodicDirection.LEVEL)) {
                var events = study.events().stream().filter(event -> event.direction() == direction).toList();
                var matching = events.stream().filter(DirectionalIntervalStudy.Event::matchesTheory).toList();
                double duration = events.stream().mapToDouble(DirectionalIntervalStudy.Event::seconds).sum();
                double matchingDuration = matching.stream().mapToDouble(DirectionalIntervalStudy.Event::seconds).sum();
                summary.add(row(intervalDirection(direction), Integer.toString(events.size()), seconds(duration),
                        Integer.toString(matching.size()), seconds(matchingDuration),
                        Integer.toString(events.size() - matching.size()), seconds(duration - matchingDuration)));
            }
            table(document, new String[]{t("report.direction", "Direction", "Yön"), "n",
                    t("report.duration", "Duration", "Süre"),
                    t("report.directional.onTheory", "Theory match", "Kuramsal"),
                    t("report.directional.theoryDuration", "Matching duration", "Kuramsal süre"),
                    t("report.directional.offTheory", "No reference match", "Referansla eşleşmeyen"),
                    t("report.directional.outsideDuration", "Outside-theory duration", "Kuram dışı süre")}, summary);
            if (study.events().isEmpty()) {
                paragraph(document, t("report.directional.empty", "No pitch events were measured inside this interval.",
                        "Bu aralıkta ölçülebilen perde olayı bulunmadı."));
                return;
            }
            IntervalPlotData plots = new IntervalPlotData(study, frames, chartStep);
            String total = t("report.directional.totalChart", "Pitch distribution by total duration", "Toplam çalım süresine göre perde dağılımı");
            heading(document, total, 1);
            addPicture(document, durationDistribution(study, plots, false), total, true);
            paragraph(document, t("report.directional.totalChartNotes",
                    "{0} Hc bins show accumulated duration by pitch category. {1}",
                    "{0} Hc genişliğindeki bölmeler, perde sınıfına göre toplam çalım süresini gösterir. {1}",
                    number(plots.step, 2), intervalDurationNotes(plots.events) + " " + peakDuration(plots, 0))
                    + " " + t("report.directional.chartMethod",
                    "Vibrato and glide candidates are grouped at the frequency where the pitch track spends the most time. The event table retains the original measurements. The charts use square-root scales to make short bars visible.",
                    "Vibrato ve glisendo adayları, frekans izinin en uzun kaldığı konumda birleştirilir. Olay tablosu özgün ölçümleri korur. Grafiklerde kısa çubukları görünür kılmak için karekök ölçeği kullanılır."));

            String directional = t("report.directional.directionChart", "Duration distribution by direction", "Yönlere göre çalım süresi dağılımı");
            heading(document, directional, 1);
            addPicture(document, durationDistribution(study, plots, true), directional, true);
            paragraph(document, t("report.directional.directionChartNotes",
                    "At a step of {0} Hc, the three panels share the pitch axis. Each panel has its own duration scale in seconds.",
                    "{0} Hc adımda üç panel aynı perde eksenini kullanır. Her panelin saniye ölçeği ayrıdır.", number(plots.step, 2))
                    + " " + INTERVAL_DIRECTIONS.stream().map(direction ->
                            intervalDirection(direction) + " · " + intervalDurationNotes(plots.events.stream()
                                    .filter(event -> event.direction() == direction).toList())
                                    + " " + peakDuration(plots, INTERVAL_DIRECTIONS.indexOf(direction) + 1))
                            .collect(java.util.stream.Collectors.joining(" ")));

            String frequency = t("report.directional.frequencyChart", "Pitch counts and mean playing times",
                    "Perde sıklığı ve ortalama çalım süresi");
            heading(document, frequency, 1);
            addPicture(document, frequencyDistribution(study, plots), frequency, true);
            paragraph(document, t("report.directional.frequencyChartNotes",
                    "Events falling on the same {0} Hc step are combined. At a midpoint, the pitch is rounded away from its nearest theoretical centre. The number inside the bar is the event count. The label outside the bar is the mean duration in milliseconds.",
                    "Aynı {0} Hc basamağına düşen olaylar birleştirilir. İki basamağın ortasındaki ölçüm, en yakın kuramsal merkezden uzağa yuvarlanır. Çubuğun içindeki sayı olay adedini, dışındaki etiket ortalama çalım süresini milisaniye olarak gösterir.", number(plots.step, 2))
                    + " " + INTERVAL_DIRECTIONS.stream().map(direction -> {
                        int index = INTERVAL_DIRECTIONS.indexOf(direction);
                        return plots.rows.stream().filter(row -> row.bins().get(index).count() > 0)
                                .max(Comparator.comparingInt(row -> row.bins().get(index).count()))
                                .map(row -> {
                                    var bin = row.bins().get(index);
                                    return t("report.directional.mostFrequent",
                                            "{0}: {1} is most frequent or tied, with {2} events averaging {3} ms.",
                                            "{0} grubu için en sık çalınan satırlardan biri {1}. Bu satırda {2} olay var ve ortalama süre {3} ms.",
                                            intervalDirection(direction), row.label(), Integer.toString(bin.count()),
                                            number(1000 * bin.seconds() / bin.count(), 0));
                                }).orElse("");
                    }).filter(value -> !value.isEmpty()).collect(java.util.stream.Collectors.joining(" ")));
            heading(document, t("report.directional.intervalEvents", "Individual pitch events", "Perde olaylarının tek tek dökümü"), 1);
            table(document, new String[]{t("report.time", "Time", "Zaman"), t("report.duration", "Duration", "Süre"),
                    t("report.direction", "Direction", "Yön"), t("report.directional.match", "Theory match", "Kuramsal eşleşme"),
                    t("report.directional.measuredHz", "Measured Hz", "Ölçülen Hz"),
                    t("report.directional.referencePitch", "Reference pitch / Hz", "Kuramsal perde / Hz"),
                    t("report.directional.deltaHz", "Frequency Hz", "Frekans Hz"),
                    t("report.directional.deltaHc", "Comma Hc", "Koma Hc"), "Cent"}, study.events().stream().map(event ->
                    row(timeRange(event.start(), event.end()), seconds(event.seconds()), intervalDirection(event.direction()),
                            intervalCategory(event.category()),
                            number(event.measuredHertz(), 3), event.reference() + " / " + number(event.referenceHertz(), 3),
                            signed(event.deviationHertz(), 3), signed(event.deviationHc(), 3),
                            signed(event.deviationCent(), 2))).toList());
            paragraph(document, t("report.directional.eventNotes",
                    "The start and end times identify each measurement in the source recording. The duration and all three differences refer to the same measured event.",
                    "Başlangıç ve bitiş zamanları her ölçümün kaynak kayıttaki yerini gösterir. Süre ve üç birimdeki fark aynı ölçülen olaya aittir."));
        });
    }

    private static String intervalDirection(MelodicDirection direction) {
        return switch (direction) {
            case ASCENDING -> t("direction.ascending", "Ascending", "Çıkıcı");
            case DESCENDING -> t("direction.descending", "Descending", "İnici");
            case LEVEL -> t("direction.interval.level", "Level / mixed", "Durağan / karma");
        };
    }

    private static String intervalDurationNotes(List<ChartEvent> events) {
        return java.util.Arrays.stream(DirectionalIntervalStudy.Category.values()).map(category -> {
            var selected = events.stream().filter(event -> event.category() == category).toList();
            return t("report.directional.categoryDuration", "{0} has {1} events totalling {2}.",
                    "{0} sınıfında {1} olayın toplam süresi {2}.", intervalCategory(category),
                    Integer.toString(selected.size()), seconds(selected.stream()
                            .mapToDouble(ChartEvent::seconds).sum()));
        }).collect(java.util.stream.Collectors.joining(" "));
    }

    private static String peakDuration(IntervalPlotData data, int panel) {
        double[][] values = data.durations[panel];
        int peak = 0;
        double maximum = 0;
        for (int i = 0; i < values.length; i++) {
            double duration = java.util.Arrays.stream(values[i]).sum();
            if (duration > maximum) {
                maximum = duration;
                peak = i;
            }
        }
        if (maximum == 0) return "";
        return t("report.directional.peakDuration",
                "The longest total duration is in the {0}–{1} Hc bin, with {2}.",
                "En uzun toplam süre {0}–{1} Hc bölmesinde ölçülmüştür ({2}).",
                number(data.low + peak * data.step, 2),
                number(Math.min(data.high, data.low + (peak + 1) * data.step), 2), seconds(maximum));
    }

    private static final List<MelodicDirection> INTERVAL_DIRECTIONS =
            List.of(MelodicDirection.DESCENDING, MelodicDirection.ASCENDING, MelodicDirection.LEVEL);
    private static final Color[] INTERVAL_COLORS =
            {new Color(213, 231, 247), new Color(223, 163, 67), new Color(166, 28, 57)};

    private static String intervalCategory(DirectionalIntervalStudy.Category category) {
        return switch (category) {
            case MAKAM -> t("report.directional.makamPitch", "Makam pitch", "Makam perdesi");
            case SYSTEM -> t("report.directional.systemPitch", "Other system pitch", "Ses sistemindeki diğer perde");
            case OUTSIDE -> t("report.directional.offTheory", "No reference match", "Referansla eşleşmeyen");
        };
    }

    private record IntervalBin(int[] categories, double seconds) {
        int count() { return java.util.Arrays.stream(categories).sum(); }
    }

    private record ChartEvent(double position, double seconds, MelodicDirection direction,
                              DirectionalIntervalStudy.Category category) { }

    private static List<ChartEvent> chartEvents(DirectionalIntervalStudy study, List<PitchFrame> frames,
                                                double low, double high) {
        var events = study.events();
        List<ChartEvent> result = new ArrayList<>();
        int firstFrame = 0;
        for (int first = 0; first < events.size();) {
            var event = events.get(first);
            while (firstFrame < frames.size() && frames.get(firstFrame).timeSeconds() < event.start()) firstFrame++;
            int best = -1;
            double bestPosition = 0;
            MelodicDirection bestDirection = event.direction();
            for (int end = first; end < events.size() && end < first + 18; end++) {
                if (end > first && events.get(end).start() - events.get(end - 1).end() > .025) break;
                if (events.get(end).end() - event.start() > .45) break;
                List<Double> trace = new ArrayList<>();
                double previousTime = Double.NaN;
                for (int f = firstFrame; f < frames.size(); f++) {
                    var frame = frames.get(f);
                    if (frame.timeSeconds() >= events.get(end).end()) break;
                    if (!frame.voiced() || frame.confidence() < .70) continue;
                    if (frame.timeSeconds() - previousTime > .021) {
                        trace.clear();
                        break;
                    }
                    trace.add(hc(frame.hertz(), study.tonicHertz()));
                    previousTime = frame.timeSeconds();
                }
                if (trace.size() < 5) continue;
                double span = java.util.Collections.max(trace) - java.util.Collections.min(trace);
                double net = trace.getLast() - trace.getFirst();
                double travel = 0;
                double largestStep = 0;
                var dwell = new java.util.TreeMap<Long, Integer>();
                for (int i = 0; i < trace.size(); i++) {
                    dwell.merge(Math.round(10 * trace.get(i)), 1, Integer::sum);
                    if (i > 0) {
                        double change = Math.abs(trace.get(i) - trace.get(i - 1));
                        travel += change;
                        largestStep = Math.max(largestStep, change);
                    }
                }
                boolean glide = Math.abs(net) >= .4 && Math.abs(net) >= .65 * travel;
                boolean oscillation = span >= .5 && Math.abs(net) <= .60 * span;
                if (largestStep > .85 || !(glide || oscillation)) continue;
                double middle = trace.stream().sorted().toList().get(trace.size() / 2);
                double modal = dwell.entrySet().stream().max(Comparator
                        .<java.util.Map.Entry<Long, Integer>>comparingInt(java.util.Map.Entry::getValue)
                        .thenComparingDouble(entry -> -Math.abs(entry.getKey() / 10.0 - middle)))
                        .orElseThrow().getKey() / 10.0;
                if (modal < low - 1e-5 || modal > high + 1e-5) continue;
                best = end;
                bestPosition = Math.max(low, Math.min(high, modal));
                bestDirection = net >= .4 ? MelodicDirection.ASCENDING
                        : net <= -.4 ? MelodicDirection.DESCENDING : MelodicDirection.LEVEL;
            }
            if (best < 0) {
                result.add(new ChartEvent(hc(event.measuredHertz(), study.tonicHertz()),
                        event.seconds(), event.direction(), event.category()));
                first++;
            } else {
                double seconds = events.subList(first, best + 1).stream()
                        .mapToDouble(DirectionalIntervalStudy.Event::seconds).sum();
                var center = nearestCenter(study, bestPosition);
                var category = Math.abs(bestPosition - center.hc()) > DirectionalIntervalStudy.MATCH_TOLERANCE_HC
                        ? DirectionalIntervalStudy.Category.OUTSIDE : center.category();
                result.add(new ChartEvent(bestPosition, seconds, bestDirection, category));
                first = best + 1;
            }
        }
        return result;
    }

    private static DirectionalIntervalStudy.Center nearestCenter(DirectionalIntervalStudy study, double position) {
        return study.centers().stream().min(Comparator.comparingDouble(center -> Math.abs(center.hc() - position)))
                .orElseThrow();
    }

    private static final class IntervalPlotData {
        final double low, high, step;
        final double[][][] durations;
        final List<DirectionalIntervalStudy.Center> named;
        final List<FrequencyRow> rows;
        final List<ChartEvent> events;

        IntervalPlotData(DirectionalIntervalStudy study, List<PitchFrame> frames, double chartStep) {
            low = hc(study.lowerHertz(), study.tonicHertz());
            high = hc(study.upperHertz(), study.tonicHertz());
            step = chartStep == 1 ? 1 : .5;
            int count = Math.max(1, (int) Math.ceil((high - low) / step - 1e-5));
            durations = new double[4][count][3];
            named = study.centers().stream().filter(center -> center.hc() > low + 1e-5 && center.hc() < high - 1e-5)
                    .sorted(Comparator.comparingDouble(DirectionalIntervalStudy.Center::hc)).toList();
            events = chartEvents(study, frames, low, high);
            var counts = new java.util.TreeMap<Double, int[][]>();
            var seconds = new java.util.TreeMap<Double, double[]>();
            for (var event : events) {
                double position = event.position();
                int bin = Math.max(0, Math.min(count - 1, (int) Math.floor((position - low) / step + 1e-5)));
                int direction = INTERVAL_DIRECTIONS.indexOf(event.direction());
                int category = event.category().ordinal();
                durations[0][bin][category] += event.seconds();
                durations[direction + 1][bin][category] += event.seconds();
                double anchor = nearestCenter(study, position).hc();
                double delta = position - anchor;
                double snapped = anchor + Math.copySign(step * Math.floor(Math.abs(delta) / step + .5 + 1e-7), delta);
                double level = Math.max(low, Math.min(high, low + step * Math.round((snapped - low) / step)));
                if (Math.abs(level - high) < 1e-5) level = high;
                counts.computeIfAbsent(level, ignored -> new int[3][3])[direction][category]++;
                seconds.computeIfAbsent(level, ignored -> new double[3])[direction] += event.seconds();
            }
            for (double boundary : new double[]{low, high}) {
                counts.computeIfAbsent(boundary, ignored -> new int[3][3]);
                seconds.computeIfAbsent(boundary, ignored -> new double[3]);
            }
            rows = counts.entrySet().stream().map(entry -> {
                double level = entry.getKey();
                var center = nearestCenter(study, level);
                String name = level == low ? study.lower() : level == high ? study.upper()
                        : Math.abs(center.hc() - level) < 1e-5 ? center.name() : "";
                String label = (name.isEmpty() ? "" : name + " ") + number(level, 2) + " Hc";
                return new FrequencyRow(label, java.util.stream.IntStream.range(0, 3)
                        .mapToObj(index -> new IntervalBin(entry.getValue()[index], seconds.get(level)[index])).toList());
            }).toList();
        }
    }

    private record FrequencyRow(String label, List<IntervalBin> bins) { }

    private static double hc(double hz, double tonic) {
        return 53 * Math.log(hz / tonic) / Math.log(2);
    }

    private static void intervalBar(Graphics2D g, int x, int y, int width, int height, int category) {
        if (width <= 0 || height <= 0) return;
        sequenceBar(g, x, y, width, height, INTERVAL_COLORS[category], category == 0);
        if (category == 1) {
            g.setColor(new Color(104, 73, 31));
            for (int dy = 3; dy < height - 1; dy += 6) {
                for (int dx = 3; dx < width - 1; dx += 6) g.fillOval(x + dx, y + dy, 2, 2);
            }
        }
    }

    private static void intervalLegend(Graphics2D g) {
        int x = 94;
        g.setFont(new Font(FONT, Font.PLAIN, 23));
        for (var category : DirectionalIntervalStudy.Category.values()) {
            String label = intervalCategory(category);
            intervalBar(g, x, 24, 30, 18, category.ordinal());
            g.setColor(new Color(29, 39, 53));
            g.drawString(label, x + 40, 42);
            x += g.getFontMetrics().stringWidth(label) + 83;
        }
    }

    private static BufferedImage durationDistribution(DirectionalIntervalStudy study, IntervalPlotData data,
                                                       boolean byDirection) {
        int panels = byDirection ? 3 : 1;
        int left = 120, right = 1235, height = byDirection ? 355 : 460;
        BufferedImage image = canvas(1300, 110 + panels * height + 35);
        Graphics2D g = image.createGraphics();
        prepare(g);
        intervalLegend(g);
        intervalChartInfo(g, study, data.step);
        for (int panel = 0; panel < panels; panel++) {
            int top = 130 + panel * height, bottom = top + height - 107;
            double[][] values = data.durations[byDirection ? panel + 1 : 0];
            double max = java.util.Arrays.stream(values).mapToDouble(bin -> java.util.Arrays.stream(bin).sum()).max().orElse(0);
            double scale = Math.max(.05, max * 1.12);
            Color ink = new Color(29, 39, 53);
            g.setColor(ink);
            g.setFont(new Font(FONT, Font.BOLD, 24));
            String label = byDirection ? intervalDirection(INTERVAL_DIRECTIONS.get(panel))
                    : t("report.duration", "Duration", "Süre");
            g.drawString(label + " (s)", left, top - 27);
            g.setFont(new Font(FONT, Font.PLAIN, 21));
            for (int tick = 0; tick <= 4; tick++) {
                double value = Math.pow(tick / 4.0, 2) * scale;
                int y = valueY(Math.sqrt(value), 0, Math.sqrt(scale), top, bottom);
                g.setColor(new Color(221, 226, 232));
                g.drawLine(left, y, right, y);
                g.setColor(ink);
                g.drawString(number(value, 2), 45, y + 7);
            }
            for (int bin = 0; bin < values.length; bin++) {
                int x = axisX(data.low + bin * data.step, data, left, right) + 1;
                int edge = axisX(Math.min(data.high, data.low + (bin + 1) * data.step), data, left, right);
                double total = 0;
                for (int c = 0; c < values[bin].length; c++) {
                    int previous = valueY(Math.sqrt(total), 0, Math.sqrt(scale), top, bottom);
                    total += values[bin][c];
                    int y = valueY(Math.sqrt(total), 0, Math.sqrt(scale), top, bottom);
                    intervalBar(g, x, y, Math.max(1, edge - x - 2), previous - y, c);
                }
            }
            {
                g.setColor(ink);
                g.drawString(study.lower() + " " + number(data.low, 2), left, bottom + 29);
                String upper = study.upper() + " " + number(data.high, 2) + " Hc";
                g.drawString(upper, right - g.getFontMetrics().stringWidth(upper), bottom + 29);
                int[] available = {
                        left + g.getFontMetrics().stringWidth(study.lower() + " " + number(data.low, 2)) + 10,
                        left
                };
                int[] limit = {right - g.getFontMetrics().stringWidth(upper) - 10, right};
                for (var center : data.named) {
                    int x = axisX(center.hc(), data, left, right);
                    g.setFont(new Font(FONT, Font.PLAIN, 21));
                    g.setColor(new Color(47, 76, 102));
                    g.drawLine(x, bottom, x, bottom + 8);
                    String labelText = center.name();
                    int width = g.getFontMetrics().stringWidth(labelText);
                    int lane = Math.abs(x - Math.max(available[0], x - width / 2) - width / 2)
                            <= Math.abs(x - Math.max(available[1], x - width / 2) - width / 2) ? 0 : 1;
                    if (x + width / 2 > limit[lane]) lane = 1;
                    int start = Math.max(available[lane], Math.min(x - width / 2, limit[lane] - width));
                    if (start + width > limit[lane]) continue;
                    g.drawString(labelText, start, bottom + 29 + lane * 25);
                    available[lane] = start + width + 12;
                }
                int ticks = 6;
                for (int tick = 1; tick < ticks; tick++) {
                    double at = data.low + (data.high - data.low) * tick / ticks;
                    int x = axisX(at, data, left, right);
                    g.setColor(ink);
                    g.drawString(number(at, 2), x - 20, bottom + 79);
                }
            }
        }
        g.dispose();
        return image;
    }

    private static void intervalChartInfo(Graphics2D g, DirectionalIntervalStudy study, double step) {
        g.setColor(new Color(29, 39, 53));
        g.setFont(new Font(FONT, Font.BOLD, 22));
        g.drawString(study.lower() + " " + number(study.lowerHertz(), 3) + " Hz   ·   "
                + study.upper() + " " + number(study.upperHertz(), 3) + " Hz   ·   " + number(step, 2) + " Hc", 94, 77);
    }

    private static int axisX(double hc, IntervalPlotData data, int left, int right) {
        return left + (int) Math.round((hc - data.low) / (data.high - data.low) * (right - left));
    }

    private static BufferedImage frequencyDistribution(DirectionalIntervalStudy study, IntervalPlotData data) {
        int rowHeight = 45;
        int height = 160 + data.rows.size() * rowHeight;
        BufferedImage image = canvas(1400, height + 36);
        Graphics2D g = image.createGraphics();
        prepare(g);
        intervalLegend(g);
        intervalChartInfo(g, study, data.step);
        int left = 285, panelWidth = 365;
        int max = Math.max(1, data.rows.stream().flatMap(row -> row.bins().stream())
                .mapToInt(IntervalBin::count).max().orElse(0));
        var ink = new Color(29, 39, 53);
        for (int i = 0; i < 3; i++) {
            int x = left + i * panelWidth;
            g.setColor(ink);
            g.setFont(new Font(FONT, Font.BOLD, 25));
            g.drawString(intervalDirection(INTERVAL_DIRECTIONS.get(i)), x, 117);
            g.setFont(new Font(FONT, Font.PLAIN, 19));
            for (int tick = 0; tick <= 4; tick++) {
                int count = (int) Math.round(max * Math.pow(tick / 4.0, 2));
                if (tick > 0 && count == 0) continue;
                g.drawString(Integer.toString(count), x + (int) Math.round(Math.sqrt(count / (double) max) * 235), 143);
            }
        }
        for (int i = 0; i < data.rows.size(); i++) {
            var row = data.rows.get(i);
            int y = 160 + i * rowHeight;
            g.setColor(ink);
            var original = g.getClip();
            g.clipRect(14, y, left - 27, 37);
            String rowLabel = row.label();
            g.setFont(new Font(FONT, Font.PLAIN, 22));
            int labelWidth = g.getFontMetrics().stringWidth(rowLabel);
            if (labelWidth > left - 34) {
                g.setFont(g.getFont().deriveFont(22f * (left - 34) / labelWidth));
            }
            g.drawString(rowLabel, 18, y + 24);
            g.setClip(original);
            for (int direction = 0; direction < 3; direction++) {
                int x = left + direction * panelWidth;
                var value = row.bins().get(direction);
                int previous = 0;
                int subtotal = 0;
                for (int category = 0; category < value.categories().length; category++) {
                    subtotal += value.categories()[category];
                    int edge = (int) Math.round(Math.sqrt(subtotal / (double) max) * 235);
                    intervalBar(g, x + previous, y + 5, edge - previous, 25, category);
                    previous = edge;
                }
                if (value.count() == 0) continue;
                g.setFont(new Font(FONT, Font.BOLD, 19));
                String countLabel = Integer.toString(value.count());
                int width = g.getFontMetrics().stringWidth(countLabel);
                int labelX = x + Math.max(1, (previous - width) / 2);
                g.setColor(Color.WHITE);
                g.fillRect(labelX - 1, y + 9, width + 2, 18);
                g.setColor(ink);
                g.drawString(countLabel, labelX, y + 24);
                g.drawString(number(1000 * value.seconds() / value.count(), 0) + " ms",
                        x + previous + 8, y + 24);
            }
        }
        g.dispose();
        return image;
    }

    @FunctionalInterface
    private interface DocumentWriter { void write(XWPFDocument document) throws IOException; }

    private static void write(Path requestedPath, DocumentWriter writer) throws IOException {
        if (requestedPath == null) throw new IllegalArgumentException(t(
                "report.pathRequired", "A DOCX path is required", "DOCX yolu gerekli"));
        Path absolute = requestedPath.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, ".makamlab-special-", ".docx.part");
        boolean moved = false;
        try (XWPFDocument document = new XWPFDocument()) {
            writer.write(document);
            try (var output = Files.newOutputStream(temporary)) { document.write(output); }
        }
        try {
            try {
                Files.move(temporary, absolute, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
        } finally {
            if (!moved) Files.deleteIfExists(temporary);
        }
    }

    private static void configure(XWPFDocument document, String title) {
        document.getProperties().getCoreProperties().setTitle(title);
        document.getProperties().getCoreProperties().setCreator("MakamLab V1");
        CTSectPr section = document.getDocument().getBody().isSetSectPr()
                ? document.getDocument().getBody().getSectPr()
                : document.getDocument().getBody().addNewSectPr();
        CTPageSz size = section.isSetPgSz() ? section.getPgSz() : section.addNewPgSz();
        size.setW(BigInteger.valueOf(11_906)); size.setH(BigInteger.valueOf(16_838));
        CTPageMar margin = section.isSetPgMar() ? section.getPgMar() : section.addNewPgMar();
        margin.setTop(BigInteger.valueOf(900)); margin.setBottom(BigInteger.valueOf(900));
        margin.setLeft(BigInteger.valueOf(900)); margin.setRight(BigInteger.valueOf(900));
    }

    private static void cover(XWPFDocument document, String title,
                              SpecializedAnalysisMetadata metadata, boolean augmentedInterval, String purpose) {
        cover(document, title, metadata, augmentedInterval, purpose, false);
    }

    private static void cover(XWPFDocument document, String title, SpecializedAnalysisMetadata metadata,
                              boolean augmentedInterval, String purpose, boolean alwaysShowSystem) {
        XWPFParagraph heading = document.createParagraph();
        heading.setAlignment(ParagraphAlignment.CENTER);
        text(heading, "MakamLab", 14, true, CRIMSON);
        XWPFParagraph titleParagraph = document.createParagraph();
        titleParagraph.setAlignment(ParagraphAlignment.CENTER);
        text(titleParagraph, title, 25, true, INK);
        XWPFParagraph purposeParagraph = document.createParagraph();
        purposeParagraph.setAlignment(ParagraphAlignment.CENTER);
        text(purposeParagraph, purpose, 11, false, MUTED);
        document.createParagraph();
        String unspecified = t("common.unspecified", "Not specified", "Belirtilmedi");
        List<String[]> sourceRows = new ArrayList<>(List.of(
                row(t("report.recording", "Recording", "Kayıt"), metadata.sourceName()),
                row(t("report.sourcePath", "Source path", "Kaynak yolu"), metadata.sourcePath() == null ? unspecified : metadata.sourcePath().toString()),
                row(t("report.duration", "Duration", "Süre"), time(metadata.durationSeconds())),
                row(t("report.sampleRate", "Sample rate", "Örnekleme"), metadata.sampleRate() <= 0 ? unspecified
                        : number(metadata.sampleRate(), 0) + " Hz"),
                row(t("report.channel", "Analysis channel", "Analiz kanalı"),
                        ReportLocalization.displayLabel(metadata.channelDescription()))));
        var evidence = metadata.tonicEvidence();
        String referenceHertz = number(metadata.tonicHertz(), 4) + " Hz";
        if (augmentedInterval) {
            sourceRows.add(row(t("report.hicaz.approvedFrequency", "Confirmed reference frequency", "Onaylanan referans frekansı"), referenceHertz));
            sourceRows.add(row(t("report.hicaz.finalCandidate", "Final stable pitch candidate",
                    "Son kararlı ses adayı"), evidence != null && finite(evidence.finalCandidateHertz())
                    ? number(evidence.finalCandidateHertz(), 4) + " Hz" : "—"));
            sourceRows.add(row(t("report.hicaz.profile", "Comparison profile", "Karşılaştırma profili"),
                    metadata.referenceSystem() == ReferenceSystem.AEU
                            ? t("report.hicaz.aeu", "AEU Hicaz (53 Hc)", "AEU Hicaz (53 Hc)")
                            : metadata.makamName()));
        } else {
            sourceRows.add(row(t("report.makam", "Makam", "Makam"), metadata.makamName()));
            sourceRows.add(row(t("report.tonic", "Tonic", "Karar"), metadata.tonicNoteName() + " — " + referenceHertz));
        }
        if (alwaysShowSystem || metadata.referenceSystem() != ReferenceSystem.AEU) {
            sourceRows.add(row(t("report.referenceSystem", "Reference system", "Referans sistemi"),
                    metadata.referenceSystem().toString()));
        }
        sourceRows.add(row(t("report.tonicMethod", "Tonic selection method", "Karar seçim yöntemi"),
                ReportLocalization.displayLabel(metadata.tonicMethod())));
        sourceRows.add(row(t("report.application", "Application", "Uygulama"), metadata.applicationVersion()));
        sourceRows.add(row(t("report.date", "Report date", "Rapor tarihi"), ReportLocalization.dateTime(ZonedDateTime.now())));
        table(document, new String[]{t("report.sourceMethod", "Source and method", "Kaynak ve yöntem"),
                t("report.value", "Value", "Değer")}, sourceRows);
        if (augmentedInterval) {
            paragraph(document, t("report.hicaz.sourceNotes",
                    "The confirmed frequency anchors the measurements. The final stable pitch candidate is a separate estimate from the audio. The selected comparison profile supplies the reference widths.",
                    "Ölçümler onaylanan frekansa göre yapılır. Son kararlı ses adayı kayıttan ayrı olarak hesaplanır. Kuramsal aralık genişlikleri karşılaştırma profilinden alınır."));
        }
        if (augmentedInterval && evidence != null) {
            table(document, new String[]{t("report.hicaz.tonicEvidence", "Tonic evidence", "Karar kanıtı"),
                    t("report.value", "Value", "Değer")}, List.of(
                    row(t("report.hicaz.tonicSelection", "Confirmed selection window", "Onaylanan karar bölgesi"),
                            finite(evidence.startSeconds()) && finite(evidence.endSeconds())
                                    ? timeRange(evidence.startSeconds(), evidence.endSeconds()) : "—"),
                    row(t("report.hicaz.tonicFrames", "Frames used", "Kullanılan kare sayısı"),
                            evidence.frameCount() > 0 ? Integer.toString(evidence.frameCount()) : "—"),
                    row(t("report.hicaz.tonicMad", "Selection MAD (cent)", "Seçim MAD değeri (cent)"),
                            finite(evidence.inlierMadCent()) ? number(evidence.inlierMadCent(), 2) : "—"),
                    row(t("report.confidence", "Confidence", "Güven"), percent(evidence.confidence()))));
            paragraph(document, t("report.hicaz.tonicTableNotes",
                    "The time window identifies the confirmed selection. Frame count and MAD describe its sample size and pitch dispersion.",
                    "Zaman aralığı onaylanan seçimi gösterir. Kare sayısı ve MAD, seçimin örnek sayısını ve perde dağılımını açıklar."));
        }
        pageBreak(document);
    }

    private static void terminology(XWPFDocument document) {
        heading(document, t("report.readingGuide", "How to read this report", "Rapor nasıl okunur?"), 1);
        paragraph(document, t("report.guide.units", "C (cent) divides an octave into 1,200 equal parts. Hc is the Holderian comma, which divides the same octave into 53 parts; 1 Hc is approximately 22.64 C.", "C (cent), bir oktavı 1200 eşit parçaya bölen ölçüdür. Hc ise aynı oktavı 53 parçaya bölen Holder komasıdır; 1 Hc yaklaşık 22,64 C'dir."));
        paragraph(document, t("report.guide.deviation", "Deviation is the difference between the measured performance and the theoretical reference. A negative value is flatter than the reference; a positive value is sharper.", "Sapma, icrada ölçülen değerin kuramsal referanstan farkıdır. Negatif değer perdenin referanstan daha pest, pozitif değer daha dik/tiz kullanıldığını gösterir."));
        paragraph(document, t("report.guide.meanMedian", "The mean describes the overall tendency of all events. The median is the typical middle event after the values are ordered and is less affected by a single extreme value.", "Ortalama bütün olayların toplam eğilimini verir. Medyan ise değerler küçükten büyüğe sıralandığında ortada kalan tipik olaydır; tek bir aşırı değerden ortalamaya göre daha az etkilenir."));
        paragraph(document, t("report.guide.mad", "MAD describes how far events spread around the median. A smaller MAD means more consistent events; a larger MAD means more variable performance.", "MAD, olayların medyan çevresinde ne kadar yayıldığını açıklar. Küçük MAD daha birbirine yakın, büyük MAD daha değişken icra anlamına gelir."));
    }

    private static void hicazTheory(XWPFDocument document, SpecializedAnalysisMetadata metadata,
                                    HicazAugmentedIntervalStudyResult result) {
        boolean aeu = metadata.referenceSystem() == ReferenceSystem.AEU;
        heading(document, t("report.hicaz.theory", "Theoretical reference values", "Kuramsal referans değerleri"), 1);
        paragraph(document, aeu ? t("report.hicaz.referenceExplanation",
                "The tonic is degree 1. The reference sequence is 0–5–17–22 Hc. The augmented interval between degrees 2 and 3 is therefore 12 Hc, or {0} C.",
                "Karar sesi 1. derece kabul edilmiştir. Referans dizilim 0–5–17–22 Hc olarak tanımlanmıştır. Buna göre 2. ve 3. dereceler arasındaki artık aralık 12 Hc, yani {0} C olarak hesaplanır.",
                number(HicazAugmentedIntervalMeasurement.THEORETICAL_INTERVAL_CENT, 3))
                : t("report.augmented.directReference", "The selected profile’s 2↔3 reference interval is {0}.",
                        "Seçili profilin 2↔3 kuramsal aralığı {0}.", pair(reference23(result))));
        List<String[]> rows = new ArrayList<>();
        for (HicazTetrachordDegree degree : HicazTetrachordDegree.values()) {
            rows.add(row(Integer.toString(degree.number()), aeu ? degreeLabel(degree) : Integer.toString(degree.number()),
                    signed(result.referenceCent(degree), 3) + " C",
                    signed(result.referenceHc(degree), 3) + " Hc",
                    number(metadata.tonicHertz() * Math.pow(2.0, result.referenceCent(degree) / 1200.0), 4) + " Hz"));
        }
        table(document, new String[]{t("report.degree", "Degree", "Derece"), t("report.function", "Function", "İşlev"),
                t("report.relativeCent", "Relative to tonic (C)", "Karara göre C"),
                t("report.relativeHc", "Relative to tonic (Hc)", "Karara göre Hc"),
                t("report.frequency", "Frequency", "Frekans")}, rows);
        if (aeu) paragraph(document, t("report.hicaz.referenceTableNotes",
                "The four reference positions are 0, 5, 17 and 22 Hc. Their adjacent widths are 5, 12 and 5 Hc. The frequencies in the table are calculated from the confirmed reference frequency.",
                "Dört referans konumu 0, 5, 17 ve 22 Hc’dir. Komşu aralıklar 5, 12 ve 5 Hc olur. Tablodaki frekanslar onaylanan referans frekansından hesaplanır."));
    }

    private static void hicazSummary(XWPFDocument document,
                                     HicazAugmentedIntervalStudyResult result, ReferenceSystem referenceSystem) throws IOException {
        heading(document, t("report.hicaz.overallDegrees", "Overall degree summary", "Genel derece özeti"), 1);
        paragraph(document, t("report.hicaz.overallExplanation", "This table is the overall summary in which every event from reliable ascending and descending phrases is used once.", "Bu tablo, güvenilir çıkıcı ve inici cümlelerdeki olayların birer kez kullanıldığı genel özettir."));
        List<String[]> rows = new ArrayList<>();
        for (HicazTetrachordDegree degree : List.of(HicazTetrachordDegree.DEGREE_2,
                HicazTetrachordDegree.DEGREE_3, HicazTetrachordDegree.DEGREE_4)) {
            HicazDegreeStatistics s = result.overallDegreeStatistics(degree);
            rows.add(degreeStatsRow(degreeLabel(degree), s));
        }
        table(document, degreeSummaryHeaders(), rows);
        paragraph(document, t("report.hicaz.degreeTableNotes",
                "n counts the pitch events shown for each degree. A positive mean indicates a higher pitch than that degree’s reference and a negative mean indicates a lower pitch. The last column counts events within one Hc of the reference.",
                "n, her derece için ölçülen perde olayı sayısıdır. Pozitif ortalama o derecenin referansından daha tiz, negatif ortalama daha pest kullanımı gösterir. Son sütun referansa bir Hc uzaklık içinde kalan olayları sayar."));
        addPicture(document, hicazScatter(result, null), systemText(referenceSystem, t("report.hicaz.overallChart", "Overall Hicaz degree deviations", "Genel Hicaz derece sapmaları")));
        paragraph(document, t("report.hicaz.scatterNotes",
                "Each point represents an observed pitch event. The zero line is the theoretical centre of each degree. The two thinner lines mark one Hc above and below it.",
                "Her nokta bir perde olayını temsil eder. Sıfır çizgisi her derecenin kendi kuramsal merkezidir. İki ince çizgi bu merkezin bir Hc üstünü ve altını işaretler."));
    }

    private static void hicazDirectionSection(XWPFDocument document,
                                              HicazAugmentedIntervalStudyResult result,
                                              ReferenceSystem referenceSystem,
                                              HicazPhraseDirection direction) throws IOException {
        // Each direction is a complete academic comparison unit (summary table,
        // direct 2↔3 measurement and chart).  Starting it on a fresh page prevents
        // the heading/header row from being orphaned at the previous page foot.
        pageBreak(document);
        heading(document, directionLabel(direction) + " " + t("report.phrases", "phrases", "cümleler"), 1);
        List<String[]> rows = new ArrayList<>();
        for (HicazTetrachordDegree degree : List.of(HicazTetrachordDegree.DEGREE_2,
                HicazTetrachordDegree.DEGREE_3, HicazTetrachordDegree.DEGREE_4)) {
            rows.add(degreeStatsRow(degreeLabel(degree), result.degreeStatistics(direction, degree)));
        }
        table(document, degreeSummaryHeaders(), rows);
        paragraph(document, t("report.hicaz.degreeTableNotes",
                "n counts the pitch events shown for each degree. A positive mean indicates a higher pitch than that degree’s reference and a negative mean indicates a lower pitch. The last column counts events within one Hc of the reference.",
                "n, her derece için ölçülen perde olayı sayısıdır. Pozitif ortalama o derecenin referansından daha tiz, negatif ortalama daha pest kullanımı gösterir. Son sütun referansa bir Hc uzaklık içinde kalan olayları sayar."));
        HicazIntervalStatistics interval = result.intervalStatistics(direction);
        table(document, new String[]{t("report.hicaz.direct23", "Direct 2↔3 measurement", "Doğrudan 2↔3 ölçümü"), t("report.value", "Value", "Değer")}, List.of(
                row(t("report.eventCount", "Event count", "Olay sayısı"), Integer.toString(interval.count())),
                row(t("report.hicaz.theoreticalAugmented", "Theoretical augmented interval", "Kuramsal artık aralık"), number(reference23(result), 3) + " C / " + number(reference23(result) / AnalysisConfig.COMMA_CENT, 3) + " Hc"),
                row(t("report.observedMean", "Observed mean", "Ortalama gözlenen"), pair(interval.meanObservedIntervalCent())),
                row(t("report.observedMedian", "Observed median", "Medyan gözlenen"), pair(interval.medianObservedIntervalCent())),
                row(t("report.meanDeviation", "Mean deviation", "Ortalama sapma"), pair(interval.meanDeviationCent())),
                row(t("report.medianDeviation", "Median deviation", "Medyan sapma"), pair(interval.medianDeviationCent())),
                row(t("report.minimumMaximum", "Narrowest / widest", "En dar / en geniş"), pair(interval.minimumObservedIntervalCent()) + " / "
                        + pair(interval.maximumObservedIntervalCent())),
                row(t("report.withinOneHc", "Within ±1 Hc", "±1 Hc içinde"), interval.count() == 0 ? "—"
                        : interval.withinOneHcCount() + " " + t("report.events", "events", "olay") + " • " + percentValue(interval.withinOneHcPercent()))));
        paragraph(document, interval.count() == 0
                ? t("report.hicaz.noDirectNotes", "There are no accepted direct transitions for this direction.",
                        "Bu yönde ana istatistiğe giren doğrudan geçiş bulunmadı.")
                : referenceSystem != ReferenceSystem.AEU
                ? t("report.augmented.directNotes", "The mean for {0} accepted direct transitions is {1}. The theoretical interval is {2}.",
                        "Ana istatistiğe giren {0} doğrudan geçişin ortalaması {1}. Kuramsal aralık {2}.",
                        Integer.toString(interval.count()), pair(interval.meanObservedIntervalCent()), pair(reference23(result)))
                : t("report.hicaz.directNotes", "The mean for {0} accepted direct transitions is {1}, compared with the 12 Hc AEU reference.",
                        "Ana istatistiğe giren {0} doğrudan geçişin ortalaması {1}. AEU karşılaştırma değeri 12 Hc.",
                        Integer.toString(interval.count()), pair(interval.meanObservedIntervalCent())));
    }

    private static String systemText(ReferenceSystem system, String text) {
        if (system == ReferenceSystem.AEU) return text;
        return text.replace("AEU", system.toString()).replace("Hicaz ", "")
                .replace("Deviation from 12 Hc", "Deviation from reference")
                .replace("12 Hc'den sapma", "Referanstan sapma")
                .replace("12 Hc reference", "selected reference")
                .replace("12 Hc referansı", "seçili referans");
    }

    private static double reference23(HicazAugmentedIntervalStudyResult result) {
        return result.referenceCent(HicazTetrachordDegree.DEGREE_3)
                - result.referenceCent(HicazTetrachordDegree.DEGREE_2);
    }

    private static String[] degreeStatsRow(String label, HicazDegreeStatistics s) {
        return row(label, Integer.toString(s.count()), pair(s.meanDeviationCent()),
                pair(s.medianDeviationCent()), pair(s.durationWeightedDeviationCent()),
                pair(s.minimumDeviationCent()) + " / " + pair(s.maximumDeviationCent()),
                s.count() == 0 ? "—" : s.withinOneHcCount() + " • "
                        + percentValue(s.withinOneHcPercent()));
    }

    private record SequenceRow(String direction, String path, double reference, double general,
                               double ordered, int count) {
        String label() { return direction + " " + path; }
    }

    private static void hicazSequenceTables(XWPFDocument document,
                                             HicazAugmentedIntervalStudyResult result, ReferenceSystem referenceSystem) throws IOException {
        List<SequenceRow> spans = new ArrayList<>();
        List<SequenceRow> steps = new ArrayList<>();
        for (var direction : HicazPhraseDirection.values()) {
            boolean ascending = direction == HicazPhraseDirection.ASCENDING;
            String name = directionLabel(direction);
            var sequences = result.includedPhrases().stream()
                    .filter(p -> p.direction() == direction && p.events().size() == 4).toList();
            double generalSum = 0;
            for (int i = 0; i < 3; i++) {
                int index = i;
                int from = ascending ? i + 1 : 4 - i;
                int to = ascending ? from + 1 : from - 1;
                int lower = Math.min(from, to);
                double reference = result.referenceHc(HicazTetrachordDegree.fromNumber(lower + 1))
                        - result.referenceHc(HicazTetrachordDegree.fromNumber(lower));
                double general = result.transitions().stream()
                        .filter(value -> value.included() && value.direction() == direction
                                && value.lowerDegree() == lower)
                        .mapToDouble(HicazAugmentedIntervalStudyResult.Transition::observedHc)
                        .average().orElse(Double.NaN);
                double ordered = sequences.stream()
                        .mapToDouble(p -> intervalWidth(p.events().get(index), p.events().get(index + 1)))
                        .average().orElse(Double.NaN);
                steps.add(new SequenceRow(name, from + "→" + to, reference, general, ordered, sequences.size()));
                generalSum += general;
            }
            double span = sequences.stream().mapToDouble(p ->
                    intervalWidth(p.events().getFirst(), p.events().getLast())).average().orElse(Double.NaN);
            double reference = result.referenceHc(HicazTetrachordDegree.DEGREE_4)
                    - result.referenceHc(HicazTetrachordDegree.DEGREE_1);
            spans.add(new SequenceRow(name, ascending ? "1→4" : "4→1",
                    reference, generalSum, span, sequences.size()));
        }

        String spanTitle = t("report.hicaz.spanTitle", "Interval between degrees 1 and 4",
                "1. ve 4. derece arasındaki toplam aralık");
        String stepTitle = t("report.hicaz.stepTitle", "Six adjacent intervals", "Altı komşu aralık");
        String spanLabel = t("report.hicaz.orderedSpans", "Mean in ordered four-degree sequences",
                "Sıralı dörtlülerde ortalama");
        String stepLabel = t("report.hicaz.orderedPairs", "Mean of ordered adjacent intervals",
                "Sıralı ikili aralık ortalaması");
        String spanGeneral = t("report.hicaz.generalSum", "Sum of general adjacent means",
                "Genel komşu ortalamalarının toplamı");
        String stepGeneral = t("report.hicaz.generalMean", "General transition mean",
                "Genel geçiş ortalaması");

        heading(document, spanTitle, 1);
        paragraph(document, t("report.hicaz.spanGuide",
                "The general sum combines three means from potentially different sets of transitions. The ordered measurement uses the two endpoints of each 1→2→3→4 or 4→3→2→1 sequence, then averages the widths by direction.",
                "Genel toplam, farklı geçiş kümelerinden gelebilen üç ortalamayı toplar. Sıralı dörtlü ölçümü her 1→2→3→4 veya 4→3→2→1 dizisinin iki ucunu kullanır ve genişlikleri yönlere göre ortalar."));
        sequenceTable(document, spans, spanGeneral, spanLabel);
        paragraph(document, describeSequenceRows(spans, referenceSystem));
        addPicture(document, sequenceChart(spans, spanTitle, spanGeneral, spanLabel), spanTitle, true);
        paragraph(document, describeSequenceChart(spans, referenceSystem));

        heading(document, stepTitle, 1);
        paragraph(document, t("report.hicaz.stepGuide",
                "The ordered adjacent intervals use the same four pitch events in each sequence. Adding the three unrounded means in either direction gives the corresponding ordered four-degree mean. The general mean uses all accepted transitions for the specified pair and direction. n is the number of ordered sequences.",
                "Sıralı ikili aralıklar her dizide aynı dört perde olayından ölçülür. Her yöndeki üç aralığın yuvarlanmamış ortalamaları toplandığında sıralı dörtlü ortalaması elde edilir. Genel ortalama, ilgili ikilinin o yöndeki tüm geçerli geçişlerini kullanır. n, sıralı dörtlü sayısıdır."));
        sequenceTable(document, steps, stepGeneral, stepLabel);
        paragraph(document, describeSequenceRows(steps, referenceSystem));
        addPicture(document, sequenceChart(steps, stepTitle, stepGeneral, stepLabel), stepTitle, true);
        paragraph(document, describeSequenceChart(steps, referenceSystem));
    }

    private static String describeSequenceRows(List<SequenceRow> rows, ReferenceSystem referenceSystem) {
        List<String> statements = new ArrayList<>();
        for (SequenceRow value : rows) {
            if (!finite(value.ordered())) {
                statements.add(t("report.hicaz.noOrderedData",
                        "{0} has no accepted ordered four-degree sequence.",
                        "{0} için geçerli sıralı dörtlü bulunmadı.", value.label()));
                continue;
            }
            statements.add(systemText(referenceSystem, t("report.hicaz.sequenceFinding",
                    "{0} measures {1} Hc in {2} ordered sequences. The AEU reference is {3} Hc and the difference is {4} Hc.",
                    "{0} için {2} sıralı dörtlüde ortalama {1} Hc ölçüldü. AEU referansı {3} Hc ve fark {4} Hc.",
                    value.label(), number(value.ordered(), 2), Integer.toString(value.count()),
                    number(value.reference(), 2), signed(value.ordered() - value.reference(), 2))));
        }
        return String.join(" ", statements);
    }

    private static String describeSequenceChart(List<SequenceRow> rows, ReferenceSystem referenceSystem) {
        var narrowest = rows.stream().filter(row -> finite(row.ordered()) && row.ordered() < row.reference())
                .min(Comparator.comparingDouble(row -> row.ordered() - row.reference()));
        var widest = rows.stream().filter(row -> finite(row.ordered()) && row.ordered() > row.reference())
                .max(Comparator.comparingDouble(row -> row.ordered() - row.reference()));
        String description = systemText(referenceSystem, t("report.hicaz.chartReadout",
                "The patterned light bars show the AEU reference. The medium bars show general values and the darker bars show ordered measurements. Bar length represents width in Hc.",
                "Açık taralı çubuklar AEU referansını, orta tondakiler genel değerleri ve daha koyu olanlar sıralı ölçümleri gösterir. Çubuk uzunluğu Hc cinsinden aralık genişliğidir."));
        if (narrowest.isPresent()) {
            var row = narrowest.orElseThrow();
            description += " " + t("report.hicaz.maxNarrowing", "The greatest narrowing is {0}, by {1} Hc.",
                    "En büyük daralma {0} için {1} Hc.", row.label(), number(row.reference() - row.ordered(), 2));
        }
        if (widest.isPresent()) {
            var row = widest.orElseThrow();
            description += " " + t("report.hicaz.maxWidening", "The greatest widening is {0}, by {1} Hc.",
                    "En büyük genişleme {0} için {1} Hc.", row.label(), number(row.ordered() - row.reference(), 2));
        }
        return description;
    }

    private static double intervalWidth(HicazDegreeEvent a, HicazDegreeEvent b) {
        return 53 * Math.abs(Math.log(b.observedHertz() / a.observedHertz()) / Math.log(2));
    }

    private static void sequenceTable(XWPFDocument document, List<SequenceRow> rows,
                                      String generalLabel, String orderedLabel) {
        table(document, new String[]{
                t("report.direction", "Direction", "Yön"),
                t("report.degreePath", "Degree path", "Derece yolu"),
                t("report.hicaz.referenceHc", "Reference (Hc)", "Referans (Hc)"),
                generalLabel + " (Hc)", orderedLabel + " (Hc)",
                t("report.hicaz.deltaHc", "Difference (Hc)", "Sapma (Hc)"), "n"},
                rows.stream().map(value -> row(value.direction(), value.path(),
                        number(value.reference(), 2), number(value.general(), 2), number(value.ordered(), 2),
                        signed(value.ordered() - value.reference(), 2), Integer.toString(value.count()))).toList());
    }

    private static BufferedImage sequenceChart(List<SequenceRow> rows, String title, String generalLabel,
                                               String orderedLabel) {
        int width = 1300, left = 245, right = 1190, top = 145, lane = 91;
        int bottom = top + lane * rows.size();
        BufferedImage image = canvas(width, bottom + 76);
        Graphics2D g = image.createGraphics();
        prepare(g);
        Color ink = new Color(29, 39, 53);
        Color[] palette = {new Color(227, 238, 248), new Color(113, 155, 200), new Color(165, 22, 54)};
        g.setColor(ink);
        g.setFont(new Font("SansSerif", Font.BOLD, 31));
        g.drawString(title, 70, 50);
        g.setFont(new Font("SansSerif", Font.PLAIN, 23));
        String[] legends = {t("report.hicaz.referenceHc", "Reference (Hc)", "Referans (Hc)"),
                generalLabel, orderedLabel};
        int legendX = 70;
        for (int i = 0; i < legends.length; i++) {
            sequenceBar(g, legendX, 81, 24, 13, palette[i], i == 0);
            g.setColor(ink);
            g.drawString(legends[i], legendX + 34, 96);
            legendX += g.getFontMetrics().stringWidth(legends[i]) + 70;
        }
        double max = rows.stream().flatMapToDouble(row ->
                java.util.stream.DoubleStream.of(row.reference(), row.general(), row.ordered()))
                .filter(Double::isFinite).max().orElse(1);
        int tickStep = rows.size() == 2 ? 5 : 2;
        double scale = Math.ceil((max + .75) / tickStep) * tickStep;
        for (int tick = 0; tick <= scale; tick += tickStep) {
            int x = left + (int) Math.round(tick * (right - left) / scale);
            g.setColor(new Color(218, 225, 233));
            g.drawLine(x, top - 10, x, bottom);
            g.setColor(ink);
            g.drawString(Integer.toString(tick), x - 8, bottom + 27);
        }
        for (int i = 0; i < rows.size(); i++) {
            SequenceRow row = rows.get(i);
            int y = top + lane * i;
            g.setColor(ink);
            g.drawString(row.label(), 70, y + 42);
            double[] values = {row.reference(), row.general(), row.ordered()};
            for (int j = 0; j < values.length; j++) {
                double value = values[j];
                int barY = y + 23 * j;
                int barWidth = finite(value) ? (int) Math.round(value * (right - left) / scale) : 0;
                if (finite(value) && barWidth > 0) sequenceBar(g, left, barY, barWidth, 15, palette[j], j == 0);
                g.setColor(ink);
                g.drawString(number(value, 2), left + barWidth + 9, barY + 16);
            }
        }
        g.setColor(ink);
        g.drawString("Hc", right + 35, bottom + 27);
        g.dispose();
        return image;
    }

    private static void sequenceBar(Graphics2D g, int x, int y, int width, int height,
                                    Color fill, boolean patterned) {
        g.setColor(fill);
        g.fillRect(x, y, width, height);
        if (patterned) {
            Graphics2D hatch = (Graphics2D) g.create();
            hatch.clipRect(x, y, width, height);
            hatch.setColor(new Color(150, 163, 173));
            for (int start = x - height; start < x + width; start += 10) {
                hatch.drawLine(start, y + height, start + height, y);
            }
            hatch.dispose();
        }
        g.setColor(new Color(56, 66, 80));
        g.drawRect(x, y, width, height);
    }

    private record Comparison(String label, double reference, double[] observed) {
        int count() { return observed.length; }
        double mean() { return java.util.Arrays.stream(observed).average().orElse(Double.NaN); }
        double median() { return SpecializedAnalysisDocxExporter.median(observed); }
        double mad() {
            double center = median();
            return SpecializedAnalysisDocxExporter.median(java.util.Arrays.stream(observed)
                    .map(value -> Math.abs(value - center)).sorted().toArray());
        }
    }

    private static double median(double[] sorted) {
        if (sorted.length == 0) return Double.NaN;
        return (sorted[sorted.length / 2] + sorted[(sorted.length - 1) / 2]) / 2;
    }

    private static void hicazComparisons(XWPFDocument document,
                                         HicazAugmentedIntervalStudyResult result, ReferenceSystem referenceSystem) throws IOException {
        heading(document, systemText(referenceSystem, t("report.hicaz.comparison", "Directional comparison with the AEU reference", "Yönlere göre AEU referans karşılaştırması")), 1);
        paragraph(document, t("report.hicaz.comparisonMethod",
                "Degree positions are measured from the fixed tonic. Intervals use the ratio of the two neighbouring events. Complete and partial paths have separate samples.",
                "Derece konumları sabit karara göredir. Aralıklar iki komşu olayın frekans oranından hesaplanır. Tam ve kısmi yolların örnekleri ayrı gösterilir."));
        for (var direction : HicazPhraseDirection.values()) {
            for (boolean complete : new boolean[]{true, false}) {
                String group = directionLabel(direction) + " — " + (complete
                        ? t("report.hicaz.completePaths", "Ordered tetrachords", "Sıralı Dörtlü")
                        : t("report.hicaz.partialPaths", "Other degree paths", "Sırasız Dörtlü"));
                List<HicazDegreeEvent> events = result.includedPhrases().stream()
                        .filter(phrase -> phrase.direction() == direction)
                        .filter(phrase -> (phrase.events().size() == 4) == complete)
                        .flatMap(phrase -> phrase.events().stream()).distinct().toList();
                List<Comparison> degrees = new ArrayList<>();
                for (var degree : HicazTetrachordDegree.values()) {
                    degrees.add(new Comparison(Integer.toString(degree.number()), result.referenceHc(degree),
                            events.stream().filter(event -> event.degree() == degree)
                                    .mapToDouble(HicazDegreeEvent::observedRelativeHc).sorted().toArray()));
                }
                List<Comparison> intervals = new ArrayList<>();
                for (int lower = 1; lower <= 3; lower++) {
                    int first = lower;
                    double reference = result.referenceHc(HicazTetrachordDegree.fromNumber(lower + 1))
                            - result.referenceHc(HicazTetrachordDegree.fromNumber(lower));
                    intervals.add(new Comparison(lower + "–" + (lower + 1), reference,
                            result.transitions().stream().filter(HicazAugmentedIntervalStudyResult.Transition::included)
                                    .filter(value -> value.direction() == direction && value.completeTetrachord() == complete
                                            && value.lowerDegree() == first)
                                    .mapToDouble(HicazAugmentedIntervalStudyResult.Transition::observedHc)
                                    .sorted().toArray()));
                }
                heading(document, group, 2);
                if (!complete) paragraph(document, t("report.hicaz.partialPathDefinition", "The Other degree paths group includes short paths and paths that skip a degree. Interval averages use observed adjacent transitions that meet the analysis criteria.", "Sırasız Dörtlü grubu, dört dereceyi sırayla tamamlamayan kısa dizileri ve derece atlayan yolları kapsar. Aralık ortalamalarına ölçüm ölçütlerini karşılayan komşu geçişler girer."));
                addPicture(document, hicazComparisonChart(group, degrees, intervals), group);
                paragraph(document, systemText(referenceSystem, t("report.hicaz.profileChartNotes", "Squares and dashed lines show AEU reference values. Circles and solid lines show measured means. Each label gives the value in Hc. The left panel shows degree positions from the confirmed frequency. The right panel shows adjacent interval widths. The measured line breaks where no accepted measurement exists.", "Kareler ve kesikli çizgiler AEU referansını, daireler ve düz çizgiler ölçülen ortalamayı gösterir. Her etikette Hc değeri yazılıdır. Sol panel onaylanan frekansa göre derece konumlarını, sağ panel komşu aralık genişliklerini verir. Geçerli ölçüm olmadığı yerde ortalama çizgisi kesilir.")));
                List<String[]> rows = new ArrayList<>();
                for (Comparison value : java.util.stream.Stream.concat(degrees.stream(), intervals.stream()).toList()) {
                    rows.add(row(value.label(), Integer.toString(value.count()), number(value.reference(), 2),
                            number(value.mean(), 2), number(value.median(), 2), number(value.mad(), 2),
                            signed(value.mean() - value.reference(), 2)));
                }
                table(document, new String[]{t("report.hicaz.degreeOrInterval", "Degree or interval", "Derece veya aralık"),
                        "n", t("report.hicaz.referenceHc", "Reference (Hc)", "Referans (Hc)"),
                        t("report.hicaz.meanHc", "Mean (Hc)", "Ortalama (Hc)"),
                        t("report.hicaz.medianHc", "Median (Hc)", "Medyan (Hc)"), "MAD (Hc)",
                        t("report.hicaz.deltaHc", "Difference (Hc)", "Sapma (Hc)")}, rows);
                paragraph(document, intervals.stream().map(value -> t("report.hicaz.profileTableNotes",
                        "Interval {0} averages {1} Hc from {2} measurements, with a reference of {3} Hc.",
                        "{0} aralığının {2} ölçümdeki ortalaması {1} Hc, referansı {3} Hc.",
                        value.label(), number(value.mean(), 2), Integer.toString(value.count()),
                        number(value.reference(), 2))).collect(java.util.stream.Collectors.joining(" ")));
            }
        }
    }

    private static BufferedImage hicazComparisonChart(String group, List<Comparison> degrees, List<Comparison> intervals) {
        BufferedImage image = canvas(1300, 570);
        Graphics2D g = image.createGraphics();
        prepare(g);
        Color referenceColor = new Color(227, 238, 248);
        Color observedColor = new Color(165, 22, 54);
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.setColor(new Color(29, 39, 53));
        g.drawString(group, 100, 31);
        g.setColor(referenceColor);
        sequenceBar(g, 100, 52, 20, 20, referenceColor, true);
        g.setColor(new Color(45, 56, 70));
        g.drawString(t("report.hicaz.referenceHc", "Reference (Hc)", "Referans (Hc)"), 136, 70);
        g.setColor(observedColor);
        g.fillOval(415, 52, 20, 20);
        g.setColor(new Color(29, 39, 53));
        g.drawString(t("report.hicaz.meanHc", "Mean (Hc)", "Ortalama (Hc)"), 451, 70);
        hicazChartPanel(g, degrees, 100, 650, -5, 25, 5,
                t("report.hicaz.degreePositions", "Degree positions from tonic", "Karara göre derece konumları"),
                referenceColor, observedColor);
        hicazChartPanel(g, intervals, 745, 1250, 0, 20, 4,
                t("report.hicaz.intervalWidths", "Adjacent interval widths", "Komşu aralık genişlikleri"),
                referenceColor, observedColor);
        g.dispose();
        return image;
    }

    private static void hicazChartPanel(Graphics2D g, List<Comparison> values, int left, int right,
                                        int min, int max, int step, String title, Color reference, Color observed) {
        int top = 145, bottom = 480;
        Color ink = new Color(29, 39, 53);
        g.setColor(ink);
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.drawString(title, left, 115);
        g.setFont(new Font("SansSerif", Font.PLAIN, 20));
        for (int tick = min; tick <= max; tick += step) {
            int y = valueY(tick, min, max, top, bottom);
            g.setColor(new Color(221, 226, 232));
            g.drawLine(left, y, right, y);
            g.setColor(ink);
            g.drawString(Integer.toString(tick), left - 43, y + 7);
        }
        var normalStroke = g.getStroke();
        int spacing = (right - left) / values.size();
        for (int index = 1; index < values.size(); index++) {
            Comparison prior = values.get(index - 1);
            Comparison current = values.get(index);
            int x = left + (2 * index + 1) * (right - left) / (2 * values.size());
            g.setColor(new Color(61, 99, 137));
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                    10, new float[]{9, 7}, 0));
            g.drawLine(x - spacing - 13, valueY(prior.reference(), min, max, top, bottom),
                    x - 13, valueY(current.reference(), min, max, top, bottom));
            if (prior.count() > 0 && current.count() > 0) {
                g.setColor(observed);
                g.setStroke(new BasicStroke(3));
                g.drawLine(x - spacing + 15, valueY(prior.mean(), min, max, top, bottom),
                        x + 15, valueY(current.mean(), min, max, top, bottom));
            }
        }
        g.setStroke(normalStroke);
        for (int index = 0; index < values.size(); index++) {
            Comparison value = values.get(index);
            int x = left + (2 * index + 1) * (right - left) / (2 * values.size());
            int referenceY = valueY(value.reference(), min, max, top, bottom);
            sequenceBar(g, x - 21, referenceY - 8, 16, 16, reference, true);
            comparisonLabel(g, number(value.reference(), 2), x - 13, referenceY, false, top, bottom);
            if (value.count() > 0) {
                int meanY = valueY(value.mean(), min, max, top, bottom);
                g.setColor(observed);
                g.fillOval(x + 6, meanY - 9, 18, 18);
                comparisonLabel(g, number(value.mean(), 2), x + 15, meanY, true, top, bottom);
            }
            g.setColor(ink);
            g.drawString(value.label(), x - 12, bottom + 30);
            g.drawString("n=" + value.count(), x - 20, bottom + 58);
        }
    }

    private static void comparisonLabel(Graphics2D graphics, String value, int x, int y,
                                        boolean measured, int top, int bottom) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setFont(new Font("SansSerif", measured ? Font.BOLD : Font.PLAIN, 22));
        int width = g.getFontMetrics().stringWidth(value) + 10;
        int labelX = measured ? x + 13 : x - width - 9;
        int preferredY = measured ? y - 40 : y - 32;
        int labelY = preferredY < top ? Math.min(bottom - 27, y + 13) : preferredY;
        g.setColor(new Color(96, 109, 124));
        g.drawLine(x + (measured ? 6 : -6), y + (labelY > y ? 5 : -5),
                measured ? labelX : labelX + width, labelY + 13);
        g.setColor(Color.WHITE);
        g.fillRoundRect(labelX, labelY, width, 27, 6, 6);
        g.setColor(new Color(184, 195, 206));
        g.drawRoundRect(labelX, labelY, width, 27, 6, 6);
        g.setColor(new Color(29, 39, 53));
        g.drawString(value, labelX + 5, labelY + 21);
        g.dispose();
    }

    private static void hicazPhrases(XWPFDocument document,
                                     HicazAugmentedIntervalStudyResult result, ReferenceSystem referenceSystem) {
        heading(document, t("report.hicaz.detectedPhrases", "Detected directional phrases", "Tespit edilen yönsel cümleler"), 1);
        List<String[]> rows = result.phrases().stream().map(value -> row(
                Integer.toString(value.index()), directionLabel(value.direction()), value.pathLabel(),
                timeRange(value.startSeconds(), value.endSeconds()), seconds(value.durationSeconds()),
                percent(value.confidence()), value.included() ? primaryStatus() : auditStatus(),
                value.included() ? "—" : localizedReason(value.auditReason()))).toList();
        table(document, new String[]{"#", t("report.direction", "Direction", "Yön"), t("report.degreePath", "Degree path", "Derece yolu"),
                t("report.time", "Time", "Zaman"), t("report.duration", "Duration", "Süre"),
                t("report.confidence", "Confidence", "Güven"), t("report.status", "Status", "Durum"), t("report.description", "Description", "Açıklama")}, rows);
        paragraph(document, t("report.hicaz.phraseTableNotes", "Of {0} paths, {1} enter the primary statistics. The audit rows record why the remaining paths were set aside.",
                "{0} derece yolunun {1} tanesi ana istatistiğe girer. Diğer yolların dışarıda bırakılma gerekçeleri denetim satırlarında yazılıdır.",
                Integer.toString(result.phrases().size()), Integer.toString(result.includedPhrases().size())));

        heading(document, t("report.hicaz.directMeasurements", "Direct augmented-interval measurements", "Doğrudan artık aralık ölçümleri"), 2);
        List<String[]> intervalRows = result.directIntervals().stream().map(value -> row(
                Integer.toString(value.index()), Integer.toString(value.phraseIndex()),
                directionLabel(value.direction()), timeRange(value.startSeconds(), value.endSeconds()),
                pair(value.observedIntervalCent()), pair(value.deviationCent()),
                percent(value.confidence()), value.included() ? primaryStatus()
                        : localizedReason(value.auditReason()))).toList();
        table(document, new String[]{"#", t("report.phrase", "Phrase", "Cümle"), t("report.direction", "Direction", "Yön"),
                t("report.time", "Time", "Zaman"), t("report.observedInterval", "Observed interval C/Hc", "Gözlenen aralık C/Hc"),
                systemText(referenceSystem, t("report.deviationFrom12Hc", "Deviation from 12 Hc", "12 Hc'den sapma")),
                t("report.confidence", "Confidence", "Güven"), t("report.status", "Status", "Durum")}, intervalRows);
        paragraph(document, systemText(referenceSystem, t("report.hicaz.directTableNotes",
                "Each row links a measured middle interval to its source phrase and shows its width relative to the 12 Hc reference.",
                "Her satır ölçülen 2↔3 aralığını kaynak cümlesiyle eşleştirir ve 12 Hc referansına göre genişliğini gösterir.")));
        heading(document, t("report.hicaz.transitionAudit", "Adjacent transition endpoints",
                "Komşu geçişlerin uç olayları"), 2);
        paragraph(document, t("report.hicaz.transitionRule",
                "For repeated degrees the departure uses the last part and the arrival uses the first part. × indicates the number of parts. The primary sample requires endpoints of at least 60 ms and a gap of at most 100 ms.",
                "Tekrarlanan derecede çıkışın son, varışın ilk parçası kullanılır. × işareti parça sayısını gösterir. Ana örneklemde uçlar en az 60 ms ve aralarındaki boşluk en çok 100 ms olmalıdır."));
        table(document, new String[]{t("report.phrase", "Phrase", "Cümle"),
                t("report.degreePath", "Degree path", "Derece yolu"),
                t("report.hicaz.departure", "Departure", "Çıkış ucu"),
                t("report.hicaz.arrival", "Arrival", "Varış ucu"),
                t("report.hicaz.gap", "Gap", "Boşluk"),
                t("report.observedInterval", "Observed interval C/Hc", "Gözlenen aralık C/Hc"),
                t("report.status", "Status", "Durum")},
                result.transitions().stream().map(value -> row(
                        Integer.toString(value.phraseIndex()),
                        value.before().degree().number() + "→" + value.after().degree().number(),
                        transitionEndpoint(value.before(), value.fromPartCount()),
                        transitionEndpoint(value.after(), value.toPartCount()), seconds(value.gapSeconds()),
                        pair(value.observedHc() * AnalysisConfig.COMMA_CENT),
                        value.included() ? primaryStatus() : localizedReason(value.auditReason()))).toList());
        paragraph(document, t("report.hicaz.endpointTableNotes",
                "The two time ranges show the source events used for the interval. The status marks whether the transition contributes to the general means.",
                "İki zaman aralığı ölçümde kullanılan perde olaylarını gösterir. Durum sütunu geçişin genel ortalamaya katılıp katılmadığını belirtir."));
    }

    private static String transitionEndpoint(HicazDegreeEvent event, int parts) {
        return "#" + event.index() + "  " + number(event.observedHertz(), 3) + " Hz\n"
                + timeRange(event.startSeconds(), event.endSeconds()) + "  " + percent(event.confidence())
                + (parts > 1 ? "  ×" + parts : "");
    }

    private static void hicazEvents(XWPFDocument document,
                                    HicazAugmentedIntervalStudyResult result) {
        heading(document, t("report.hicaz.individualDegrees", "Individual degree events", "Derece olaylarının tek tek dökümü"), 1);
        List<String[]> rows = result.events().stream().sorted(Comparator.comparingDouble(
                HicazDegreeEvent::startSeconds)).map(value -> row(
                Integer.toString(value.index()), degreeLabel(value.degree()),
                timeRange(value.startSeconds(), value.endSeconds()), seconds(value.durationSeconds()),
                number(value.observedHertz(), 3) + " Hz", pair(value.observedRelativeCent()),
                pair(value.deviationCent()), intonationLabel(value), percent(value.confidence()) + " / " + number(value.stabilityCent(), 1),
                value.included() ? t("report.primaryCandidate", "Primary-statistics candidate", "Ana istatistik adayı")
                        : localizedReason(value.auditReason()))).toList();
        table(document, new String[]{"#", t("report.degree", "Degree", "Derece"), t("report.time", "Time", "Zaman"),
                t("report.duration", "Duration", "Süre"), "Hz", t("report.relativeCHc", "Relative to tonic C/Hc", "Karara göre C/Hc"),
                t("report.deviationCHc", "Deviation C/Hc", "Sapma C/Hc"), t("report.interpretation", "Interpretation", "Yorum"),
                t("report.hicaz.confidenceSpread", "Confidence / spread (cent)", "Güven / dağılım (cent)"), t("report.status", "Status", "Durum")}, rows);
        paragraph(document, t("report.hicaz.eventTableNotes",
                "The table contains {0} degree events. Its time ranges and frequencies allow individual measurements to be checked against the recording.",
                "Tabloda {0} perde olayı var. Zaman aralıkları ve frekanslar, tek tek ölçümlerin ses kaydından kontrol edilmesini sağlar.",
                Integer.toString(rows.size())));
        heading(document, t("report.hicaz.registerAudit", "Octave and periodicity evidence",
                "Oktav ve periyodisite kanıtı"), 2);
        paragraph(document, t("report.hicaz.registerMethod",
                "Scores describe waveform periodicity at half, observed and twice the reported frequency. Octave candidates are flagged for review and retain their original frequency.",
                "Puanlar dalga biçiminin yarım, ölçülen ve çift frekanstaki periyodisitesini gösterir. Oktav adayları denetim için işaretlenir ve özgün frekans korunur."));
        table(document, new String[]{"#", t("report.time", "Time", "Zaman"), "Hz",
                t("report.relativeCHc", "Relative to tonic C/Hc", "Karara göre C/Hc"), "⌊Hc/53⌋",
                "½× / 1× / 2×", t("report.status", "Status", "Durum")},
                result.events().stream().filter(value -> value.registerEvidence() != null
                        && value.registerEvidence().suspected()).map(value -> row(
                        Integer.toString(value.index()), timeRange(value.startSeconds(), value.endSeconds()),
                        number(value.observedHertz(), 3), pair(value.observedRelativeCent()),
                        Integer.toString((int) Math.floor(value.observedRelativeHc() / 53)),
                        number(value.registerEvidence().half(), 3) + " / "
                                + number(value.registerEvidence().observed(), 3) + " / "
                                + number(value.registerEvidence().twice(), 3),
                        t("report.hicaz.octaveSuspected", "Octave candidate", "Oktav şüphesi"))).toList());
        paragraph(document, t("report.hicaz.octaveTableNotes",
                "Each flagged row shows competing periodicity scores and keeps the reported frequency for review.",
                "İşaretlenen satırlar alternatif periyodisite puanlarını gösterir. Ölçülen frekans denetim için korunur."));
    }

    private static void glissandoTheory(XWPFDocument document,
                                        PitchPairGlissandoStudyResult result) {
        var request = result.request();
        heading(document, t("report.glissando.pairReference", "Selected pitch pair and theoretical reference", "Seçilen perde çifti ve kuramsal referans"), 1);
        table(document, new String[]{t("report.measure", "Measure", "Ölçüt"), t("report.lowerPitch", "Lower pitch", "Alt perde"), t("report.upperPitch", "Upper pitch", "Üst perde")}, List.of(
                row(t("report.pitch", "Pitch", "Perde"), request.lowerPitchName(), request.upperPitchName()),
                row(t("report.relativeToTonic", "Relative to tonic", "Karara göre"), pair(request.lowerRelativeCent()), pair(request.upperRelativeCent())),
                row(t("report.theoreticalFrequency", "Theoretical frequency", "Kuramsal frekans"), number(request.lowerHertz(), 4) + " Hz",
                        number(request.upperHertz(), 4) + " Hz")));
        paragraph(document, t("report.glissando.spanScope", "Theoretical span: {0}. Scan mode: {1}.", "Kuramsal genişlik {0}. Tarama biçimi: {1}.",
                pair(request.theoreticalSpanCent()), scopeLabel(request.scopeMode().label())));
    }

    private static void glissandoSummary(XWPFDocument document,
                                         PitchPairGlissandoStudyResult result) {
        heading(document, t("report.glissando.directionSummary", "Glissando summary by direction", "Yönlere göre glissando özeti"), 1);
        table(document, new String[]{t("report.direction", "Direction", "Yön"), "n", t("report.meanDuration", "Mean duration", "Ort. süre"),
                t("report.medianDuration", "Median duration", "Medyan süre"), t("report.meanStart", "Mean start C/Hc", "Ort. başlangıç C/Hc"),
                t("report.meanEnd", "Mean end C/Hc", "Ort. bitiş C/Hc"), t("report.meanSpan", "Mean span C/Hc", "Ort. genişlik C/Hc"),
                t("report.intervalError", "Interval error C/Hc", "Aralık hatası C/Hc"),
                t("report.meanSpeed", "Mean speed C/s / Hc/s", "Ort. hız C/sn / Hc/sn"),
                t("report.reverseMovement", "Reverse movement C/Hc", "Geri dönüş C/Hc"),
                t("report.monotonicity", "Monotonicity", "Tek yön %"), t("report.confidence", "Confidence", "Güven")},
                List.of(glissStatsRow(result.ascendingStatistics()),
                        glissStatsRow(result.descendingStatistics())));
        paragraph(document, t("report.glissando.countSummary", "Primary statistics contain {0} events; the audit layer contains {1} candidates.", "Ana istatistikte {0} olay; denetim katmanında {1} aday bulunmaktadır.",
                result.primaryEvents().size(), result.auditEvents().size()));
    }

    private static String[] glissStatsRow(PitchPairGlissandoStatistics s) {
        return row(directionLabel(s.direction()), Integer.toString(s.count()),
                seconds(s.meanDurationSeconds()), seconds(s.medianDurationSeconds()),
                pair(s.meanStartRelativeCent()), pair(s.meanEndRelativeCent()),
                pair(s.meanSpanCent()), pair(s.meanIntervalErrorCent()),
                finite(s.meanSignedSpeedCentPerSecond())
                        ? signed(s.meanSignedSpeedCentPerSecond(), 1) + " / "
                        + signed(s.meanSignedSpeedHcPerSecond(), 3) : "—",
                pair(s.meanReverseMovementCent()), percent(s.meanMonotonicity()), percent(s.meanConfidence()));
    }

    private static void glissandoDirectionSection(XWPFDocument document,
                                                  PitchPairGlissandoStudyResult result,
                                                  GlissandoDirection direction) throws IOException {
        heading(document, directionLabel(direction) + " " + t("report.glissandos", "glissandos", "glissandolar"), 1);
        List<PitchPairGlissandoEvent> events = direction == GlissandoDirection.ASCENDING
                ? result.ascendingEvents() : result.descendingEvents();
        if (events.isEmpty()) {
            paragraph(document, t("report.glissando.noneForDirection", "No {0} glissando meets the primary statistical criteria.", "Ana istatistik koşullarını karşılayan {0} glissando bulunmamıştır.",
                    ReportLocalization.lowerCase(directionLabel(direction))));
        } else {
            addPicture(document, glissandoChart(result, direction), directionLabel(direction) + " " + t("report.glissando.paths", "glissando paths", "glissando yolları"));
        }
    }

    private static void glissandoEvents(XWPFDocument document,
                                        PitchPairGlissandoStudyResult result) {
        heading(document, t("report.glissando.individualEvents", "Individual glissando events", "Glissando olaylarının tek tek dökümü"), 1);
        List<String[]> rows = result.events().stream().map(value -> row(
                Integer.toString(value.index()), directionLabel(value.direction()), shapeLabel(value.shape()),
                timeRange(value.startSeconds(), value.endSeconds()), seconds(value.durationSeconds()),
                number(value.startHertz(), 3) + " → " + number(value.endHertz(), 3) + " Hz",
                pair(value.startRelativeCent()) + " → " + pair(value.endRelativeCent()),
                pair(value.startEndpointDeviationCent()) + " → " + pair(value.endEndpointDeviationCent()),
                pair(value.observedSpanCent()), pair(value.intervalErrorCent()),
                signed(value.signedSpeedCentPerSecond(), 1) + " "
                        + t("unit.centPerSecond", "C/s", "C/sn") + " / "
                        + signed(value.signedSpeedHcPerSecond(), 3) + " "
                        + t("unit.hcPerSecond", "Hc/s", "Hc/sn"),
                pair(value.reverseMovementCent()), percent(value.monotonicity()),
                percent(value.voicedCoverage()), percent(value.confidence()),
                value.primary() ? primaryStatus() : localizedReason(value.auditReason()))).toList();
        table(document, new String[]{"#", t("report.direction", "Direction", "Yön"), t("report.shape", "Shape", "Biçim"),
                t("report.time", "Time", "Zaman"), t("report.duration", "Duration", "Süre"),
                t("report.startEndHz", "Start→end Hz", "Başlangıç→bitiş Hz"),
                t("report.relativeCHc", "Relative to tonic C/Hc", "Karara göre C/Hc"),
                t("report.endpointDeviations", "Endpoint deviations C/Hc", "Uç sapmaları C/Hc"),
                t("report.span", "Span", "Genişlik"), t("report.intervalError", "Interval error", "Aralık hatası"),
                t("report.speed", "Speed", "Hız"), t("report.reverseMovement", "Reverse movement", "Geri dönüş"),
                t("report.monotonicity", "Monotonicity", "Tek yön %"), t("report.f0Coverage", "F0 coverage", "F0 kapsamı"),
                t("report.confidence", "Confidence", "Güven"), t("report.status", "Status", "Durum")}, rows);
    }

    private static void methodAndLimits(XWPFDocument document, List<String> methods,
                                        List<String> limitations) {
        heading(document, t("report.methodSummary", "Method summary", "Yöntem özeti"), 1);
        for (String value : methods) bullet(document, value);
        heading(document, t("report.limitations", "Interpretive limitations", "Yorumlama sınırları"), 1);
        for (String value : limitations) bullet(document, value);
    }

    private static BufferedImage hicazScatter(HicazAugmentedIntervalStudyResult result,
                                              HicazPhraseDirection direction) {
        int width = 1300, height = 520;
        BufferedImage image = canvas(width, height);
        Graphics2D g = image.createGraphics(); prepare(g);
        int left = 120, right = width - 70, top = 80, bottom = height - 95;
        g.setColor(new Color(29, 39, 53)); g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.drawString(direction == null
                ? t("report.chart.overallDeviations", "Overall degree deviations", "Genel derece sapmaları")
                : directionLabel(direction) + " " + t("report.chart.degreeDeviations", "degree deviations", "derece sapmaları"), left, 45);
        double limit = 90.0;
        g.setFont(new Font("SansSerif", Font.PLAIN, 20));
        g.drawString("Hc", left - 65, top - 16);
        for (int tick = -3; tick <= 3; tick++) {
            int y = valueY(tick * AnalysisConfig.COMMA_CENT, -limit, limit, top, bottom);
            g.setColor(new Color(100, 112, 129));
            g.drawString(Integer.toString(tick), left - 44, y + 6);
        }
        int zeroY = valueY(0.0, -limit, limit, top, bottom);
        g.setColor(new Color(45, 55, 70)); g.setStroke(new BasicStroke(3f));
        g.drawLine(left, zeroY, right, zeroY);
        g.setColor(new Color(190, 31, 52, 90)); g.setStroke(new BasicStroke(2f));
        int plusOne = valueY(AnalysisConfig.COMMA_CENT, -limit, limit, top, bottom);
        int minusOne = valueY(-AnalysisConfig.COMMA_CENT, -limit, limit, top, bottom);
        g.drawLine(left, plusOne, right, plusOne); g.drawLine(left, minusOne, right, minusOne);
        for (int degreeIndex = 0; degreeIndex < 3; degreeIndex++) {
            int degreeNumber = degreeIndex + 2;
            int x = left + (degreeIndex + 1) * (right - left) / 4;
            g.setColor(new Color(201, 210, 220)); g.drawLine(x, top, x, bottom);
            g.setFont(new Font("SansSerif", Font.BOLD, 24)); g.setColor(new Color(29, 39, 53));
            g.drawString(degreeNumber + ". " + t("report.degree", "Degree", "derece"), x - 55, bottom + 38);
            final int number = degreeNumber;
            List<HicazDegreeEvent> events = result.events().stream()
                    .filter(HicazDegreeEvent::included)
                    .filter(value -> value.degree().number() == number)
                    .filter(value -> result.includedPhrases().stream()
                            .filter(phrase -> direction == null || phrase.direction() == direction)
                            .anyMatch(phrase -> phrase.events().stream()
                                    .anyMatch(event -> event.index() == value.index())))
                    .toList();
            for (int i = 0; i < events.size(); i++) {
                HicazDegreeEvent event = events.get(i);
                int jitter = ((i % 7) - 3) * 8;
                int y = valueY(clamp(event.deviationCent(), -limit, limit), -limit, limit, top, bottom);
                g.setColor(new Color(169, 22, 50, 210)); g.fillOval(x + jitter - 7, y - 7, 14, 14);
            }
        }
        g.setFont(new Font("SansSerif", Font.PLAIN, 19)); g.setColor(new Color(91, 111, 134));
        g.drawString(t("report.chart.zeroExplanation", "The zero line is the theoretical centre; above is sharper and below is flatter.", "0 çizgisi kuramsal merkezi; üst taraf dik, alt taraf pest kullanımı gösterir."), left, height - 25);
        g.dispose(); return image;
    }

    private static BufferedImage glissandoChart(PitchPairGlissandoStudyResult result,
                                                GlissandoDirection direction) {
        int width = 1300, height = 560;
        BufferedImage image = canvas(width, height);
        Graphics2D g = image.createGraphics(); prepare(g);
        int left = 110, right = width - 70, top = 80, bottom = height - 95;
        var request = result.request();
        g.setColor(new Color(29, 39, 53)); g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.drawString(directionLabel(direction) + " " + t("report.glissando.paths", "glissando paths", "glissando yolları"), left, 45);
        double min = request.lowerRelativeCent() - AnalysisConfig.COMMA_CENT;
        double max = request.upperRelativeCent() + AnalysisConfig.COMMA_CENT;
        int lowY = valueY(request.lowerRelativeCent(), min, max, top, bottom);
        int highY = valueY(request.upperRelativeCent(), min, max, top, bottom);
        g.setStroke(new BasicStroke(2f)); g.setColor(new Color(35, 104, 168, 150));
        g.drawLine(left, lowY, right, lowY); g.drawLine(left, highY, right, highY);
        g.setFont(new Font("SansSerif", Font.PLAIN, 20)); g.setColor(new Color(35, 104, 168));
        g.drawString(request.lowerPitchName(), left + 5, lowY - 8);
        g.drawString(request.upperPitchName(), left + 5, highY - 8);
        List<PitchPairGlissandoEvent> events = direction == GlissandoDirection.ASCENDING
                ? result.ascendingEvents() : result.descendingEvents();
        int lane = Math.max(1, (right - left) / Math.max(1, events.size()));
        for (int i = 0; i < events.size(); i++) {
            PitchPairGlissandoEvent event = events.get(i);
            int x1 = left + i * lane + lane / 6;
            int x2 = left + (i + 1) * lane - lane / 6;
            int y1 = valueY(clamp(event.startRelativeCent(), min, max), min, max, top, bottom);
            int y2 = valueY(clamp(event.endRelativeCent(), min, max), min, max, top, bottom);
            g.setColor(new Color(169, 22, 50, 210));
            g.setStroke(new BasicStroke(event.shape().name().equals("DIRECT") ? 6f : 9f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x1, y1, x2, y2); g.fillOval(x1 - 7, y1 - 7, 14, 14); g.fillOval(x2 - 7, y2 - 7, 14, 14);
            g.setFont(new Font("SansSerif", Font.PLAIN, 17)); g.setColor(new Color(91, 111, 134));
            g.drawString("#" + event.index(), x1, bottom + 28);
        }
        g.setFont(new Font("SansSerif", Font.PLAIN, 19)); g.setColor(new Color(91, 111, 134));
        g.drawString(t("report.chart.redLine", "Each red line shows the measured start and end positions of one event.", "Her kırmızı çizgi bir olayın ölçülen başlangıç ve bitiş konumunu gösterir."), left, height - 24);
        g.dispose(); return image;
    }

    private static BufferedImage canvas(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); g.setColor(new Color(252, 250, 247));
        g.fillRect(0, 0, width, height); g.dispose(); return image;
    }

    private static void prepare(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private static int valueY(double value, double min, double max, int top, int bottom) {
        return bottom - (int) Math.round((value - min) / (max - min) * (bottom - top));
    }

    private static void addPicture(XWPFDocument document, BufferedImage image, String description)
            throws IOException {
        addPicture(document, image, description, false);
    }

    private static void addPicture(XWPFDocument document, BufferedImage image, String description,
                                   boolean preserveAspect) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        try (ByteArrayInputStream input = new ByteArrayInputStream(bytes.toByteArray())) {
            XWPFRun run = paragraph.createRun();
            run.addPicture(input, Document.PICTURE_TYPE_PNG, description + ".png",
                    Units.toEMU(500), Units.toEMU(preserveAspect ? Math.min(635, 500.0 * image.getHeight() / image.getWidth()) : 215));
        } catch (Exception exception) {
            throw new IOException(t("report.chartInsertFailed", "The report chart could not be inserted", "Rapor grafiği eklenemedi"), exception);
        }
        XWPFParagraph caption = document.createParagraph();
        caption.setAlignment(ParagraphAlignment.CENTER);
        text(caption, description, 9, false, MUTED);
    }

    private static void table(XWPFDocument document, String[] headers, List<String[]> rows) {
        XWPFTable table = document.createTable(Math.max(1, rows.size() + 1), headers.length);
        table.setWidth("100%"); table.setTableAlignment(TableRowAlign.CENTER);
        styleBorders(table);
        table.getRow(0).setRepeatHeader(true);
        for (int column = 0; column < headers.length; column++) {
            setCell(table.getRow(0).getCell(column), headers[column], true, HEADER);
        }
        for (int row = 0; row < rows.size(); row++) {
            String[] values = rows.get(row);
            for (int column = 0; column < headers.length; column++) {
                String value = column < values.length ? values[column] : "";
                setCell(table.getRow(row + 1).getCell(column), value, false,
                        row % 2 == 0 ? "FFFFFF" : "F6F8FA");
            }
        }
        for (int row = 0; row < table.getNumberOfRows(); row++) {
            table.getRow(row).setCantSplitRow(true);
        }
        document.createParagraph().setSpacingAfter(40);
    }

    private static void styleBorders(XWPFTable table) {
        CTTblPr properties = table.getCTTbl().getTblPr();
        CTTblBorders borders = properties.isSetTblBorders() ? properties.getTblBorders()
                : properties.addNewTblBorders();
        for (CTBorder border : List.of(borders.addNewTop(), borders.addNewLeft(), borders.addNewBottom(),
                borders.addNewRight(), borders.addNewInsideH(), borders.addNewInsideV())) {
            border.setVal(STBorder.SINGLE); border.setColor(BORDER); border.setSz(BigInteger.valueOf(4));
        }
    }

    private static void setCell(XWPFTableCell cell, String value, boolean bold, String fill) {
        CTTcPr properties = cell.getCTTc().isSetTcPr() ? cell.getCTTc().getTcPr() : cell.getCTTc().addNewTcPr();
        CTShd shade = properties.isSetShd() ? properties.getShd() : properties.addNewShd();
        shade.setFill(fill);
        XWPFParagraph paragraph = cell.getParagraphs().get(0);
        paragraph.setSpacingAfter(0); paragraph.setSpacingBefore(0);
        text(paragraph, value == null || value.isBlank() ? "—" : value, 8.2, bold, INK);
    }

    private static void heading(XWPFDocument document, String value, int level) {
        XWPFParagraph paragraph = document.createParagraph();
        if (!paragraph.getCTP().isSetPPr()) paragraph.getCTP().addNewPPr();
        paragraph.setKeepNext(true);
        paragraph.setSpacingBefore(level == 1 ? 160 : 100);
        paragraph.setSpacingAfter(70);
        text(paragraph, value, level == 1 ? 18 : 14, true, INK);
        if (level == 1) {
            XWPFRun line = paragraph.createRun(); line.addBreak();
            XWPFRun accent = paragraph.createRun(); accent.setText("━━━━"); accent.setColor(CRIMSON);
            accent.setFontSize(8);
        }
    }

    private static void paragraph(XWPFDocument document, String value) {
        XWPFParagraph paragraph = document.createParagraph(); paragraph.setSpacingAfter(80);
        text(paragraph, value, 10.5, false, INK);
    }

    private static void bullet(XWPFDocument document, String value) {
        XWPFParagraph paragraph = document.createParagraph(); paragraph.setIndentationLeft(300);
        paragraph.setSpacingAfter(55); text(paragraph, "• " + value, 10.2, false, INK);
    }

    private static void pageBreak(XWPFDocument document) {
        XWPFParagraph paragraph = document.createParagraph(); paragraph.setPageBreak(true);
    }

    private static XWPFRun text(XWPFParagraph paragraph, String value, double size,
                                boolean bold, String color) {
        XWPFRun run = paragraph.createRun(); run.setText(value == null ? "" : value);
        run.setFontFamily(FONT); run.setFontSize(size); run.setBold(bold); run.setColor(color);
        return run;
    }

    private static String[] row(String... values) { return values; }
    private static boolean finite(double value) { return Double.isFinite(value); }
    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
    private static String number(double value, int decimals) {
        return ReportLocalization.number(value, decimals);
    }
    private static String signed(double value, int decimals) {
        return ReportLocalization.signed(value, decimals);
    }
    private static String pair(double cent) {
        return finite(cent) ? signed(cent, 2) + " C / "
                + signed(cent / AnalysisConfig.COMMA_CENT, 3) + " Hc" : "—";
    }
    private static String percent(double ratio) {
        return finite(ratio) ? ReportLocalization.percentValue(ratio * 100.0, 1) : "—";
    }
    private static String percentValue(double value) {
        return finite(value) ? ReportLocalization.percentValue(value, 1) : "—";
    }
    private static String seconds(double value) {
        return finite(value) ? number(value, 3) + " " + t("unit.secondsShort", "s", "sn") : "—";
    }
    private static String time(double seconds) {
        int total = (int) Math.max(0, Math.round(seconds));
        return String.format(java.util.Locale.ROOT, "%02d:%02d", total / 60, total % 60);
    }
    private static String timeRange(double start, double end) {
        return number(start, 3) + "–" + number(end, 3) + " " + t("unit.secondsShort", "s", "sn");
    }

    private static String[] degreeSummaryHeaders() {
        return new String[]{t("report.degree", "Degree", "Derece"), "n",
                t("report.mean", "Mean C/Hc", "Ortalama C/Hc"),
                t("report.median", "Median C/Hc", "Medyan C/Hc"),
                t("report.weightedMean", "Duration-weighted mean C/Hc", "Süre ağ. ort. C/Hc"),
                t("report.minimumMaximum", "Lowest / highest", "En pest / en dik"), "±1 Hc"};
    }

    private static String directionLabel(HicazPhraseDirection direction) {
        return direction == HicazPhraseDirection.ASCENDING
                ? t("report.ascending", "Ascending", "Çıkıcı")
                : t("report.descending", "Descending", "İnici");
    }

    private static String directionLabel(GlissandoDirection direction) {
        return direction == GlissandoDirection.ASCENDING
                ? t("report.ascending", "Ascending", "Çıkıcı")
                : t("report.descending", "Descending", "İnici");
    }

    private static String shapeLabel(com.makambox.studio.study.glissando.GlissandoShape shape) {
        return switch (shape) {
            case DIRECT -> t("report.shape.direct", "Direct", "Düz");
            case WITH_REVERSAL -> t("report.shape.reversal", "With reversal", "Geri dönüşlü");
            case MIXED -> t("report.shape.mixed", "Mixed", "Karma");
        };
    }

    private static String intonationLabel(HicazDegreeEvent event) {
        if (event.pest()) return t("report.flatter", "Flatter", "Pest");
        if (event.dik()) return t("report.sharper", "Sharper", "Dik");
        return t("report.theoreticalCentre", "Theoretical centre", "Kuramsal merkez");
    }

    private static String degreeLabel(HicazTetrachordDegree degree) {
        return switch (degree) {
            case DEGREE_1 -> t("report.degreeOneTonic", "Degree 1 (tonic)", "1. derece (karar)");
            case DEGREE_2 -> t("report.degreeTwo", "Degree 2", "2. derece");
            case DEGREE_3 -> t("report.degreeThree", "Degree 3", "3. derece");
            case DEGREE_4 -> t("report.degreeFour", "Degree 4", "4. derece");
        };
    }

    private static String scopeLabel(String value) {
        return switch (value) {
            case "Uç temasları zorunlu" -> t("report.scope.endpointContactRequired",
                    "Endpoint contacts required", "Uç temasları zorunlu");
            case "Seçili açık aralık" -> t("report.scope.openInterval",
                    "Selected open interval", "Seçili açık aralık");
            default -> ReportLocalization.displayLabel(value);
        };
    }

    private static String localizedReason(String value) {
        if (value == null || value.isBlank()) return "—";
        return java.util.Arrays.stream(value.split(";\\s*"))
                .map(ReportLocalization::reason)
                .collect(java.util.stream.Collectors.joining("; "));
    }

    private static String primaryStatus() {
        return t("report.primaryStatistics", "Primary statistics", "Ana istatistik");
    }

    private static String auditStatus() {
        return t("report.audit", "Audit", "Denetim");
    }

    private static String t(String key, String english, String turkish, Object... arguments) {
        return ReportLocalization.text(key, english, turkish, arguments);
    }
}
