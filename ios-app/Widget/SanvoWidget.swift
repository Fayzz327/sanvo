import AppIntents
import Foundation
import SwiftUI
import WidgetKit

struct VocabTimelineEntry: TimelineEntry {
    let date: Date
    let snapshot: WordSnapshot
}

struct VocabTimelineProvider: TimelineProvider {
    func placeholder(in context: Context) -> VocabTimelineEntry {
        var state = VocabState.default
        let snap = VocabEngine.snapshot(state: &state, at: Date())
        return VocabTimelineEntry(date: Date(), snapshot: snap)
    }

    func getSnapshot(in context: Context, completion: @escaping (VocabTimelineEntry) -> Void) {
        var state = VocabEngine.loadState()
        let snap = VocabEngine.snapshot(state: &state, at: Date())
        completion(VocabTimelineEntry(date: Date(), snapshot: snap))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<VocabTimelineEntry>) -> Void) {
        var currentState = VocabEngine.loadState()
        let now = Date()
        _ = VocabEngine.ensureDailyDeck(state: &currentState, for: now)
        VocabEngine.saveState(currentState)

        let stepMinutes = max(1, currentState.intervalMin)
        let cal = Calendar.current
        let baseDate = cal.date(bySetting: .second, value: 0, of: now) ?? now
        var entries: [VocabTimelineEntry] = []
        var workingState = currentState

        for i in 0..<60 {
            let entryDate = (i == 0)
                ? now
                : (cal.date(byAdding: .minute, value: i * stepMinutes, to: baseDate) ?? now.addingTimeInterval(Double(i * stepMinutes * 60)))
            let snap = VocabEngine.snapshot(state: &workingState, at: entryDate)
            entries.append(VocabTimelineEntry(date: entryDate, snapshot: snap))
        }

        completion(Timeline(entries: entries, policy: .atEnd))
    }
}

extension Color {
    init(hex: String, opacity: Double = 1.0) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var int: UInt64 = 0
        Scanner(string: cleaned).scanHexInt64(&int)
        let r = Double((int >> 16) & 0xFF) / 255.0
        let g = Double((int >> 8) & 0xFF) / 255.0
        let b = Double(int & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: opacity)
    }
}

struct SanvoWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: VocabTimelineEntry

    private var snap: WordSnapshot { entry.snapshot }

    var body: some View {
        Group {
            switch family {
            case .accessoryInline:
                LockScreenInlineView(snap: snap)
            case .accessoryCircular:
                LockScreenCircularView(snap: snap)
            case .accessoryRectangular:
                LockScreenRectangularView(snap: snap)
            default:
                homeScreenBody
            }
        }
        .containerBackground(for: .widget) {
            backgroundView
        }
    }

    @ViewBuilder
    private var homeScreenBody: some View {
        switch snap.theme {
        case .terminal:
            TerminalWidgetView(snap: snap, family: family)
        case .sticky:
            StickyWidgetView(snap: snap, family: family)
        case .gradient:
            GradientWidgetView(snap: snap, family: family)
        case .flashcard:
            FlashcardWidgetView(snap: snap, family: family)
        }
    }

    @ViewBuilder
    private var backgroundView: some View {
        switch family {
        case .accessoryInline, .accessoryCircular, .accessoryRectangular:
            Color.clear
        default:
            switch snap.theme {
            case .terminal:
                LinearGradient(
                    colors: [Color(hex: "090d10"), Color(hex: "0c1d18"), Color(hex: "0a0e12")],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
            case .sticky:
                LinearGradient(
                    colors: [Color(hex: "f97316"), Color(hex: "ec4899")],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
            case .gradient:
                LinearGradient(
                    colors: [Color(hex: "4c1d95"), Color(hex: "9333ea"), Color(hex: "ec4899")],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
            case .flashcard:
                LinearGradient(
                    colors: [Color(hex: "0a1612"), Color(hex: "11291f"), Color(hex: "0c1c16")],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
            }
        }
    }
}

// MARK: - Word Visual Illustration Badge
private struct WordVisualBadge: View {
    let visual: WordVisual
    let size: CGFloat

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.26, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Color(hex: visual.bg), Color(hex: visual.c, opacity: 0.34)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
            RoundedRectangle(cornerRadius: size * 0.26, style: .continuous)
                .stroke(Color(hex: visual.c, opacity: 0.58), lineWidth: 1.2)
            Text(visual.e)
                .font(.system(size: size * 0.54))
                .minimumScaleFactor(0.6)
        }
        .frame(width: size, height: size)
    }
}

// MARK: - Lock Screen Views
private struct LockScreenInlineView: View {
    let snap: WordSnapshot
    var body: some View {
        Label("\(snap.entry.word) = \(snap.entry.meaning)", systemImage: snap.entry.visual.sf)
    }
}

private struct LockScreenCircularView: View {
    let snap: WordSnapshot
    var body: some View {
        VStack(spacing: 1) {
            Image(systemName: snap.entry.visual.sf)
                .font(.system(size: 13, weight: .semibold))
            Text(snap.entry.word)
                .font(.system(size: 10, weight: .semibold))
                .lineLimit(1)
                .minimumScaleFactor(0.5)
        }
    }
}

private struct LockScreenRectangularView: View {
    let snap: WordSnapshot
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack(spacing: 4) {
                Image(systemName: snap.entry.visual.sf)
                    .font(.system(size: 12, weight: .semibold))
                Text(snap.entry.word)
                    .font(.system(size: 14, weight: .bold, design: .monospaced))
                    .lineLimit(1)
                    .minimumScaleFactor(0.65)
                Spacer(minLength: 2)
                Button(intent: MarkKnownIntent(conceptId: snap.entry.conceptId)) {
                    Image(systemName: "checkmark.circle.fill")
                        .font(.system(size: 13))
                }
                .buttonStyle(.plain)
                Button(intent: NextWordIntent()) {
                    Image(systemName: "arrow.right.circle")
                        .font(.system(size: 13))
                }
                .buttonStyle(.plain)
            }
            Text(meaningLine)
                .font(.system(size: 11, weight: .semibold))
                .lineLimit(1)
                .minimumScaleFactor(0.72)
            Text(snap.entry.exampleTranslation.isEmpty ? snap.entry.example : snap.entry.exampleTranslation)
                .font(.system(size: 10))
                .opacity(0.82)
                .lineLimit(1)
                .minimumScaleFactor(0.72)
        }
    }

    private var meaningLine: String {
        if snap.entry.phonetic.isEmpty {
            return "\(snap.pairBadge) \u{00B7} \(snap.entry.meaning)"
        }
        return "/\(snap.entry.phonetic)/ \u{00B7} \(snap.entry.meaning)"
    }
}

// MARK: - Shared Silent Action Bar (Home Screen Medium & Large)
private struct WidgetActionBar: View {
    let snap: WordSnapshot
    let compact: Bool
    let lightMode: Bool

    var body: some View {
        HStack(spacing: compact ? 5 : 8) {
            Button(intent: MarkKnownIntent(conceptId: snap.entry.conceptId)) {
                Text("\u{2713} Hafal")
                    .font(.system(size: compact ? 10 : 12, weight: .semibold))
                    .foregroundStyle(snap.theme == .gradient ? Color(hex: "4c1d95") : .white)
                    .padding(.horizontal, compact ? 8 : 11)
                    .padding(.vertical, compact ? 4 : 6)
                    .background(
                        snap.theme == .gradient
                            ? Color.white.opacity(0.92)
                            : Color(hex: "16a34a", opacity: 0.92),
                        in: RoundedRectangle(cornerRadius: compact ? 7 : 9, style: .continuous)
                    )
            }
            .buttonStyle(.plain)

            Button(intent: NextWordIntent()) {
                Text("\u{2192} Next")
                    .font(.system(size: compact ? 10 : 12, weight: .semibold))
                    .foregroundStyle(secondaryFG)
                    .padding(.horizontal, compact ? 8 : 10)
                    .padding(.vertical, compact ? 4 : 6)
                    .background(secondaryBG, in: RoundedRectangle(cornerRadius: compact ? 7 : 9, style: .continuous))
            }
            .buttonStyle(.plain)

            Link(destination: URL(string: "sanvo://quiz")!) {
                Text("\u{26A1} Kuis")
                    .font(.system(size: compact ? 10 : 12, weight: .semibold))
                    .foregroundStyle(secondaryFG)
                    .padding(.horizontal, compact ? 8 : 10)
                    .padding(.vertical, compact ? 4 : 6)
                    .background(secondaryBG, in: RoundedRectangle(cornerRadius: compact ? 7 : 9, style: .continuous))
            }

            Link(destination: URL(string: "sanvo://settings")!) {
                Text("\u{2699} Menu")
                    .font(.system(size: compact ? 10 : 12, weight: .semibold))
                    .foregroundStyle(secondaryFG)
                    .padding(.horizontal, compact ? 8 : 10)
                    .padding(.vertical, compact ? 4 : 6)
                    .background(secondaryBG, in: RoundedRectangle(cornerRadius: compact ? 7 : 9, style: .continuous))
            }

            Spacer(minLength: 0)
        }
    }

    private var secondaryBG: Color {
        lightMode ? Color(hex: "1f2937", opacity: 0.1) : Color.white.opacity(0.12)
    }

    private var secondaryFG: Color {
        lightMode ? Color(hex: "1f2937") : Color(hex: "f1f5f9")
    }
}

private struct LargeUpcomingList: View {
    let words: [VocabEntry]
    let dark: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Rectangle()
                .fill(dark ? Color.white.opacity(0.14) : Color.black.opacity(0.12))
                .frame(height: 1)
                .padding(.vertical, 3)

            Text("NEXT TODAY")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundStyle(dark ? Color(hex: "8ba89c") : Color(hex: "6b7280"))

            ForEach(words) { item in
                HStack(spacing: 6) {
                    Text(item.visual.e)
                        .font(.system(size: 12))
                    Text(item.word)
                        .font(.system(size: 12, weight: .bold, design: .monospaced))
                        .foregroundStyle(dark ? Color(hex: "f8fafc") : Color(hex: "111827"))
                        .lineLimit(1)
                    Text("\u{2014} \(item.meaning)")
                        .font(.system(size: 12))
                        .foregroundStyle(dark ? Color(hex: "94a3b8") : Color(hex: "4b5563"))
                        .lineLimit(1)
                    Spacer(minLength: 4)
                    Text(item.level)
                        .font(.system(size: 10, design: .monospaced))
                        .foregroundStyle(dark ? Color(hex: "4ade80") : Color(hex: "6b7280"))
                }
            }
        }
    }
}

// MARK: - Theme 1: Terminal
private struct TerminalWidgetView: View {
    let snap: WordSnapshot
    let family: WidgetFamily

    private var isSmall: Bool { family == .systemSmall }
    private var isMedium: Bool { family == .systemMedium }
    private var isLarge: Bool { family == .systemLarge }

    var body: some View {
        VStack(alignment: .leading, spacing: isMedium ? 2 : 4) {
            HStack(spacing: 5) {
                Circle().fill(Color(hex: "ff5f56")).frame(width: 8, height: 8)
                Circle().fill(Color(hex: "ffbd2e")).frame(width: 8, height: 8)
                Circle().fill(Color(hex: "27c93f")).frame(width: 8, height: 8)
                if !isSmall {
                    Text(snap.pairBadge)
                        .font(.system(size: 9, weight: .bold, design: .monospaced))
                        .foregroundStyle(Color(hex: "4ade80"))
                        .padding(.leading, 4)
                }
                Spacer()
                Text(progressText)
                    .font(.system(size: isSmall ? 9 : 10, design: .monospaced))
                    .foregroundStyle(Color(hex: "8ba89c"))
            }

            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: isMedium ? 1 : 3) {
                    Text(commandText)
                        .font(.system(size: isSmall || isMedium ? 9 : 11, design: .monospaced))
                        .foregroundStyle(Color(hex: "889992"))
                        .lineLimit(1)

                    HStack(spacing: 4) {
                        Text(">")
                            .font(.system(size: isSmall ? 15 : isMedium ? 18 : 22, weight: .bold, design: .monospaced))
                            .foregroundStyle(Color(hex: "4ade80"))
                        Text(snap.entry.word)
                            .font(.system(size: isSmall ? 15 : isMedium ? 18 : 22, weight: .bold, design: .monospaced))
                            .foregroundStyle(.white)
                            .lineLimit(1)
                            .minimumScaleFactor(0.58)
                        RoundedRectangle(cornerRadius: 1)
                            .fill(Color(hex: "4ade80"))
                            .frame(width: isSmall ? 6 : isMedium ? 8 : 9, height: isSmall ? 15 : isMedium ? 18 : 22)
                        Spacer(minLength: 0)
                    }

                    Text(metaLine)
                        .font(.system(size: isSmall || isMedium ? 10 : 12, design: .monospaced))
                        .foregroundStyle(Color(hex: "9ca3af"))
                        .lineLimit(1)
                        .minimumScaleFactor(0.72)

                    Text("// \(snap.entry.meaning)")
                        .font(.system(size: isSmall || isMedium ? 11 : 13, weight: .bold, design: .monospaced))
                        .foregroundStyle(Color(hex: "4ade80"))
                        .lineLimit(isSmall ? 2 : 1)
                        .minimumScaleFactor(0.75)
                }

                WordVisualBadge(visual: snap.entry.visual, size: isSmall ? 32 : isMedium ? 46 : 56)
            }

            if !isSmall {
                Text("// \(snap.entry.example)")
                    .font(.system(size: isMedium ? 10 : 11, design: .monospaced))
                    .foregroundStyle(Color(hex: "e2e8f0"))
                    .lineLimit(isMedium ? 1 : 2)
                    .minimumScaleFactor(0.72)

                if isLarge && !snap.entry.exampleReading.isEmpty {
                    Text("// (\(snap.entry.exampleReading))")
                        .font(.system(size: 10, design: .monospaced))
                        .foregroundStyle(Color(hex: "8ba89c"))
                        .lineLimit(1)
                        .minimumScaleFactor(0.72)
                }

                if !snap.entry.exampleTranslation.isEmpty {
                    Text("// \u{21B3} \(snap.entry.exampleTranslation)")
                        .font(.system(size: isMedium ? 9 : 11, design: .monospaced))
                        .foregroundStyle(Color(hex: "94a3b8"))
                        .lineLimit(isMedium ? 1 : 2)
                        .minimumScaleFactor(0.72)
                }
            }

            if isLarge && !snap.nextWords.isEmpty {
                LargeUpcomingList(words: snap.nextWords, dark: true)
            }

            Spacer(minLength: 2)

            if isMedium || isLarge {
                WidgetActionBar(snap: snap, compact: isMedium, lightMode: false)
            }
        }
    }

    private var metaLine: String {
        if snap.entry.phonetic.isEmpty {
            return "# \(snap.entry.pos)  [\(snap.entry.level)]"
        }
        return "# \(snap.entry.phonetic)  [\(snap.entry.level)]"
    }

    private var progressText: String {
        let streak = (snap.streak > 0 && !isSmall) ? " \u{00B7} \u{1F525}\(snap.streak)" : ""
        return "words \(snap.doneCount)/\(snap.totalCount)\(streak)"
    }

    private var commandText: String {
        if snap.allDone { return "~ % sanvo --done \u{2713}" }
        if snap.box > 0 { return "~ % sanvo --\(snap.learnLang.rawValue) --srs-lv\(snap.box)" }
        return "~ % sanvo --\(snap.learnLang.rawValue) --today"
    }
}

// MARK: - Theme 2: Sticky Note
private struct StickyWidgetView: View {
    let snap: WordSnapshot
    let family: WidgetFamily

    private var isSmall: Bool { family == .systemSmall }
    private var isMedium: Bool { family == .systemMedium }
    private var isLarge: Bool { family == .systemLarge }

    var body: some View {
        VStack(alignment: .leading, spacing: isMedium ? 2 : 4) {
            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: isMedium ? 1 : 3) {
                    HStack {
                        Text(snap.entry.word)
                            .font(.system(size: isSmall ? 16 : isMedium ? 18 : 22, weight: .bold))
                            .foregroundStyle(Color(hex: "1f2937"))
                            .lineLimit(1)
                            .minimumScaleFactor(0.65)
                        Spacer()
                        if !isSmall {
                            Text("\(snap.pairBadge) \u{00B7} \(snap.doneCount)/\(snap.totalCount)")
                                .font(.system(size: 10, weight: .medium))
                                .foregroundStyle(Color(hex: "6b7280"))
                        }
                    }

                    Text(subMeta)
                        .font(.system(size: isSmall ? 10 : 11).italic())
                        .foregroundStyle(Color(hex: "6b7280"))
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)

                    Text("= \(snap.entry.meaning)")
                        .font(.system(size: isSmall ? 12 : 14, weight: .semibold))
                        .foregroundStyle(Color(hex: "111827"))
                        .lineLimit(isMedium ? 1 : 2)
                }

                WordVisualBadge(visual: snap.entry.visual, size: isSmall ? 32 : isMedium ? 46 : 56)
            }

            if !isSmall {
                Text(snap.entry.example)
                    .font(.system(size: isMedium ? 10 : 11))
                    .foregroundStyle(Color(hex: "374151"))
                    .lineLimit(isMedium ? 1 : 2)
                    .minimumScaleFactor(0.75)

                if !snap.entry.exampleTranslation.isEmpty {
                    Text("\u{21B3} \(snap.entry.exampleTranslation)")
                        .font(.system(size: isMedium ? 9 : 11).italic())
                        .foregroundStyle(Color(hex: "6b7280"))
                        .lineLimit(isMedium ? 1 : 2)
                        .minimumScaleFactor(0.75)
                }
            }

            if isLarge && !snap.nextWords.isEmpty {
                LargeUpcomingList(words: snap.nextWords, dark: false)
            }

            Spacer(minLength: 2)

            if isMedium || isLarge {
                WidgetActionBar(snap: snap, compact: isMedium, lightMode: true)
            }
        }
        .padding(isMedium ? 8 : 11)
        .background(Color(hex: "fef9c3"), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }

    private var subMeta: String {
        if snap.entry.phonetic.isEmpty {
            return "\(snap.entry.pos) \u{00B7} \(snap.entry.level)"
        }
        return "/\(snap.entry.phonetic)/ \u{00B7} \(snap.entry.level)"
    }
}

// MARK: - Theme 3: Gradient
private struct GradientWidgetView: View {
    let snap: WordSnapshot
    let family: WidgetFamily

    private var isSmall: Bool { family == .systemSmall }
    private var isMedium: Bool { family == .systemMedium }
    private var isLarge: Bool { family == .systemLarge }

    var body: some View {
        VStack(alignment: .leading, spacing: isMedium ? 2 : 4) {
            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: isMedium ? 1 : 3) {
                    HStack(alignment: .firstTextBaseline) {
                        Text(snap.entry.word)
                            .font(.system(size: isSmall ? 17 : isMedium ? 20 : 24, weight: .bold))
                            .foregroundStyle(.white)
                            .lineLimit(1)
                            .minimumScaleFactor(0.62)
                        if !isSmall {
                            Text(snap.pairBadge)
                                .font(.system(size: 10, weight: .semibold))
                                .foregroundStyle(Color.white.opacity(0.8))
                        }
                        Spacer()
                        if !isSmall {
                            Text("\(snap.doneCount)/\(snap.totalCount)")
                                .font(.system(size: 11, weight: .semibold))
                                .foregroundStyle(Color.white.opacity(0.85))
                        }
                    }

                    Text(snap.entry.phonetic.isEmpty
                         ? "\(snap.entry.pos) \u{00B7} \(snap.entry.level)"
                         : "/\(snap.entry.phonetic)/ \u{00B7} \(snap.entry.level)")
                        .font(.system(size: isSmall ? 11 : 12))
                        .foregroundStyle(Color.white.opacity(0.78))
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)

                    Text(snap.entry.meaning)
                        .font(.system(size: isSmall ? 14 : 16, weight: .bold))
                        .foregroundStyle(.white)
                        .lineLimit(isMedium ? 1 : 2)
                }

                WordVisualBadge(visual: snap.entry.visual, size: isSmall ? 32 : isMedium ? 46 : 56)
            }

            if !isSmall {
                Text(snap.entry.example)
                    .font(.system(size: isMedium ? 10 : 12))
                    .foregroundStyle(Color.white.opacity(0.92))
                    .lineLimit(isMedium ? 1 : 2)
                    .minimumScaleFactor(0.75)

                if !snap.entry.exampleTranslation.isEmpty {
                    Text("\u{21B3} \(snap.entry.exampleTranslation)")
                        .font(.system(size: isMedium ? 9 : 11).italic())
                        .foregroundStyle(Color.white.opacity(0.78))
                        .lineLimit(isMedium ? 1 : 2)
                        .minimumScaleFactor(0.75)
                }
            }

            if isLarge && !snap.nextWords.isEmpty {
                LargeUpcomingList(words: snap.nextWords, dark: true)
            }

            Spacer(minLength: 2)

            if isMedium || isLarge {
                WidgetActionBar(snap: snap, compact: isMedium, lightMode: false)
            }
        }
    }
}

// MARK: - Theme 4: Flashcard
private struct FlashcardWidgetView: View {
    let snap: WordSnapshot
    let family: WidgetFamily

    private var isSmall: Bool { family == .systemSmall }
    private var isMedium: Bool { family == .systemMedium }
    private var isLarge: Bool { family == .systemLarge }

    var body: some View {
        VStack(alignment: .leading, spacing: isMedium ? 2 : 4) {
            HStack {
                Text("\(snap.pairBadge) \u{00B7} \(snap.entry.level)")
                    .font(.system(size: isSmall ? 9 : 10, weight: .semibold))
                    .foregroundStyle(Color(hex: "6ee7b7"))
                Spacer()
                Text("\(snap.doneCount)/\(snap.totalCount)")
                    .font(.system(size: isSmall ? 9 : 10, weight: .medium))
                    .foregroundStyle(Color(hex: "9ca3af"))
            }

            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: isMedium ? 1 : 3) {
                    Text(snap.entry.word)
                        .font(.system(size: isSmall ? 18 : isMedium ? 21 : 25, weight: .bold))
                        .foregroundStyle(.white)
                        .lineLimit(1)
                        .minimumScaleFactor(0.6)

                    Text(snap.entry.meaning)
                        .font(.system(size: isSmall ? 13 : 15, weight: .bold))
                        .foregroundStyle(Color(hex: "34d399"))
                        .lineLimit(isMedium ? 1 : 2)
                }
                Spacer(minLength: 4)
                WordVisualBadge(visual: snap.entry.visual, size: isSmall ? 32 : isMedium ? 46 : 56)
            }

            if !isSmall {
                let prefix = snap.entry.phonetic.isEmpty ? "" : "/\(snap.entry.phonetic)/ \u{2014} "
                Text("\(prefix)\(snap.entry.example)")
                    .font(.system(size: isMedium ? 10 : 11))
                    .foregroundStyle(Color(hex: "e5e7eb"))
                    .lineLimit(isMedium ? 1 : 2)
                    .minimumScaleFactor(0.75)

                if !snap.entry.exampleTranslation.isEmpty {
                    Text("\u{21B3} \(snap.entry.exampleTranslation)")
                        .font(.system(size: isMedium ? 9 : 11).italic())
                        .foregroundStyle(Color(hex: "9ca3af"))
                        .lineLimit(isMedium ? 1 : 2)
                        .minimumScaleFactor(0.75)
                }
            }

            if isLarge && !snap.nextWords.isEmpty {
                LargeUpcomingList(words: snap.nextWords, dark: true)
            }

            Spacer(minLength: 2)

            if isMedium || isLarge {
                WidgetActionBar(snap: snap, compact: isMedium, lightMode: false)
            }
        }
    }
}

// MARK: - Widget Definition
struct SanvoWidget: Widget {
    let kind: String = "SanvoWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: VocabTimelineProvider()) { entry in
            SanvoWidgetView(entry: entry)
        }
        .configurationDisplayName("Sanvo")
        .description("Widget kosakata 10 bahasa dengan tombol Hafal & Next langsung di widget.")
        .supportedFamilies([
            .systemSmall,
            .systemMedium,
            .systemLarge,
            .accessoryRectangular,
            .accessoryInline,
            .accessoryCircular,
        ])
    }
}

@main
struct SanvoWidgetBundle: WidgetBundle {
    var body: some Widget {
        SanvoWidget()
    }
}
