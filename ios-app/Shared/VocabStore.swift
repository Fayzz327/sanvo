import Combine
import Foundation
import WidgetKit

/// Auto-resolves the App Group identifier even when SideStore / AltStore appends a Team ID suffix.
public enum SharedContainer {
    public static let baseGroupID = "group.com.sanvo.shared"
    private static let stateFileName = "sanvo_state_v2.json"

    public static func resolvedGroupURL() -> URL? {
        let fm = FileManager.default

        if let direct = fm.containerURL(forSecurityApplicationGroupIdentifier: baseGroupID) {
            return direct
        }

        if let provURL = Bundle.main.url(forResource: "embedded", withExtension: "mobileprovision"),
           let data = try? Data(contentsOf: provURL),
           let text = String(data: data, encoding: .isoLatin1) {
            for candidate in extractGroupIDs(from: text) {
                if let url = fm.containerURL(forSecurityApplicationGroupIdentifier: candidate) {
                    return url
                }
            }
        }

        if let bid = Bundle.main.bundleIdentifier {
            let cleaned = bid.hasSuffix(".widget") ? String(bid.dropLast(".widget".count)) : bid
            let parts = cleaned.split(separator: ".")
            if let last = parts.last, last.count >= 8 {
                let candidate = "\(baseGroupID).\(last)"
                if let url = fm.containerURL(forSecurityApplicationGroupIdentifier: candidate) {
                    return url
                }
            }
        }

        return nil
    }

    private static func extractGroupIDs(from profileText: String) -> [String] {
        var found: [String] = []
        var searchRange = profileText.startIndex..<profileText.endIndex
        let prefix = "<string>group."
        while let start = profileText.range(of: prefix, range: searchRange) {
            let valueStart = profileText.index(start.lowerBound, offsetBy: "<string>".count)
            if let end = profileText.range(of: "</string>", range: valueStart..<profileText.endIndex) {
                let id = String(profileText[valueStart..<end.lowerBound])
                if !found.contains(id) {
                    found.append(id)
                }
                searchRange = end.upperBound..<profileText.endIndex
            } else {
                break
            }
        }
        return found
    }

    public static func stateFileURL() -> URL {
        if let groupURL = resolvedGroupURL() {
            return groupURL.appendingPathComponent(stateFileName)
        }
        let docs = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first!
        return docs.appendingPathComponent(stateFileName)
    }
}

/// Core shared storage + multi-language SRS engine used by both Main App and Widget Extension.
public enum VocabEngine {
    public static let srsIntervalDays = [0, 1, 3, 7, 14, 30]

    private static let bundledConcepts: [VocabConcept] = {
        guard let url = Bundle.main.url(forResource: "vocab", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let decoded = try? JSONDecoder().decode([VocabConcept].self, from: data),
              !decoded.isEmpty else {
            return [
                VocabConcept(
                    id: "breakfast",
                    topic: "daily",
                    level: "A1",
                    pos: "noun",
                    t: [
                        "en": LangTerm(w: "breakfast", r: "brekfest", x: "I eat eggs for breakfast."),
                        "id": LangTerm(w: "sarapan", r: "", x: "Aku makan telur untuk sarapan."),
                    ]
                )
            ]
        }
        return decoded
    }()

    public static func allConcepts(for state: VocabState) -> [VocabConcept] {
        var seen = Set<String>()
        var result: [VocabConcept] = []
        let customMatching = state.customVocab
            .filter {
                ($0.learnLang == state.learnLang && $0.nativeLang == state.nativeLang) ||
                ($0.learnLang == state.nativeLang && $0.nativeLang == state.learnLang)
            }
            .map { $0.toConcept() }

        for item in customMatching + bundledConcepts {
            let key = item.id.lowercased()
            if seen.insert(key).inserted {
                result.append(item)
            }
        }
        return result
    }

    public static func allEntries(for state: VocabState) -> [VocabEntry] {
        allConcepts(for: state).map { $0.resolve(learn: state.learnLang, native: state.nativeLang) }
    }

    public static func loadState() -> VocabState {
        let url = SharedContainer.stateFileURL()
        guard let data = try? Data(contentsOf: url),
              var decoded = try? JSONDecoder().decode(VocabState.self, from: data) else {
            var initial = VocabState.default
            _ = ensureDailyDeck(state: &initial, forceRebuild: true)
            saveState(initial)
            return initial
        }
        if decoded.learnLang == decoded.nativeLang {
            decoded.nativeLang = (decoded.learnLang == .id) ? .en : .id
        }
        return decoded
    }

    public static func saveState(_ state: VocabState) {
        let url = SharedContainer.stateFileURL()
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted]
        if let data = try? encoder.encode(state) {
            try? data.write(to: url, options: [.atomic])
        }
    }

    public static func reloadWidgets() {
        WidgetCenter.shared.reloadAllTimelines()
    }

    // MARK: - Date Helpers
    public static func dateKey(for date: Date = Date()) -> String {
        let cal = Calendar.current
        let comps = cal.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", comps.year ?? 2026, comps.month ?? 1, comps.day ?? 1)
    }

    public static func addDays(_ days: Int, to dateKeyStr: String) -> String {
        let parts = dateKeyStr.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return dateKeyStr }
        let cal = Calendar.current
        let base = cal.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2])) ?? Date()
        let next = cal.date(byAdding: .day, value: days, to: base) ?? base
        return dateKey(for: next)
    }

    public static func daysBetween(_ a: String, _ b: String) -> Int {
        let pa = a.split(separator: "-").compactMap { Int($0) }
        let pb = b.split(separator: "-").compactMap { Int($0) }
        guard pa.count == 3, pb.count == 3 else { return 999 }
        let cal = Calendar.current
        let da = cal.date(from: DateComponents(year: pa[0], month: pa[1], day: pa[2])) ?? Date()
        let db = cal.date(from: DateComponents(year: pb[0], month: pb[1], day: pb[2])) ?? Date()
        return cal.dateComponents([.day], from: da, to: db).day ?? 999
    }

    private static func hashSeed(_ text: String) -> UInt32 {
        var h: UInt32 = 2166136261
        for byte in text.utf8 {
            h ^= UInt32(byte)
            h = h &* 16777619
        }
        return h
    }

    // MARK: - Per-Language SRS Keys & Mutations
    public static func srsKey(conceptId: String, learnLang: AppLanguage) -> String {
        "\(learnLang.rawValue):\(conceptId)"
    }

    public static func recordActivity(state: inout VocabState, now: Date = Date()) {
        let today = dateKey(for: now)
        if state.lastActiveDate == today { return }
        let diff = daysBetween(state.lastActiveDate, today)
        state.streak = (diff == 1) ? (state.streak + 1) : 1
        state.lastActiveDate = today
    }

    public static func srsBox(for conceptId: String, in state: VocabState) -> Int {
        let key = srsKey(conceptId: conceptId, learnLang: state.learnLang)
        return state.srs[key]?.box ?? 0
    }

    public static func promoteWord(_ conceptId: String, state: inout VocabState, now: Date = Date()) {
        let today = dateKey(for: now)
        let key = srsKey(conceptId: conceptId, learnLang: state.learnLang)
        let current = state.srs[key]?.box ?? 0
        let nextBox = min(srsIntervalDays.count - 1, current + 1)
        let due = addDays(srsIntervalDays[nextBox], to: today)
        state.srs[key] = SRSRecord(box: nextBox, nextDue: due, lastSeen: today)
        if !state.todayDone.contains(conceptId) {
            state.todayDone.append(conceptId)
        }
        recordActivity(state: &state, now: now)
    }

    public static func demoteWord(_ conceptId: String, state: inout VocabState, now: Date = Date()) {
        let today = dateKey(for: now)
        let key = srsKey(conceptId: conceptId, learnLang: state.learnLang)
        state.srs[key] = SRSRecord(box: 0, nextDue: today, lastSeen: today)
        state.todayDone.removeAll { $0 == conceptId }
        recordActivity(state: &state, now: now)
    }

    public static func masteredCount(in state: VocabState) -> Int {
        let prefix = "\(state.learnLang.rawValue):"
        return state.srs.filter { $0.key.hasPrefix(prefix) && $0.value.box >= 1 }.count
    }

    // MARK: - Daily Deck & Snapshot
    @discardableResult
    public static func ensureDailyDeck(
        state: inout VocabState,
        for date: Date = Date(),
        forceRebuild: Bool = false
    ) -> [VocabEntry] {
        let today = dateKey(for: date)
        let all = allEntries(for: state)
        let byId = Dictionary(uniqueKeysWithValues: all.map { ($0.conceptId, $0) })

        if !forceRebuild, state.todayDate == today, !state.todayWords.isEmpty {
            let existing = state.todayWords.compactMap { byId[$0] }
            if !existing.isEmpty {
                return existing
            }
        }

        let allowedLevels = Set(state.levelGroup.levels)
        let selectedTopics = Set(state.topics)
        let filtered = all.filter {
            $0.topic == VocabTopic.custom.rawValue ||
            (selectedTopics.contains($0.topic) && allowedLevels.contains($0.level))
        }
        let activePool = filtered.isEmpty ? all : filtered
        let langSeed = "\(today):\(state.learnLang.rawValue)"

        let dueReview = activePool
            .filter {
                let key = srsKey(conceptId: $0.conceptId, learnLang: state.learnLang)
                guard let rec = state.srs[key] else { return false }
                return rec.box > 0 && rec.nextDue <= today
            }
            .sorted { hashSeed(langSeed + $0.conceptId) < hashSeed(langSeed + $1.conceptId) }

        let newWords = activePool
            .filter { srsBox(for: $0.conceptId, in: state) == 0 }
            .sorted { a, b in
                let ra = LevelGroup.rank(a.level)
                let rb = LevelGroup.rank(b.level)
                if ra != rb { return ra < rb }
                return hashSeed(langSeed + a.conceptId) < hashSeed(langSeed + b.conceptId)
            }

        var selected = Array((dueReview + newWords).prefix(state.dailyGoal))
        if selected.count < state.dailyGoal {
            let chosen = Set(selected.map(\.conceptId))
            let extras = activePool
                .filter { !chosen.contains($0.conceptId) }
                .sorted { hashSeed(langSeed + $0.conceptId) < hashSeed(langSeed + $1.conceptId) }
            selected = Array((selected + extras).prefix(min(state.dailyGoal, activePool.count)))
        }

        state.todayDate = today
        state.todayWords = selected.map(\.conceptId)
        state.todayDone = []
        state.manualOffset = 0
        return selected
    }

    public static func snapshot(
        state: inout VocabState,
        at date: Date = Date(),
        themeOverride: WidgetTheme? = nil
    ) -> WordSnapshot {
        let deck = ensureDailyDeck(state: &state, for: date)
        let doneSet = Set(state.todayDone)
        let remaining = deck.filter { !doneSet.contains($0.conceptId) }
        let doneCount = deck.count - remaining.count
        let activeList = remaining.isEmpty ? deck : remaining

        let intervalSeconds = Double(max(1, state.intervalMin) * 60)
        let slot = Int(floor(date.timeIntervalSince1970 / intervalSeconds))
        let count = max(1, activeList.count)
        let rawIdx = (slot + state.manualOffset) % count
        let idx = (rawIdx + count) % count
        let entry = activeList[idx]

        var upcoming: [VocabEntry] = []
        if activeList.count > 1 {
            let limit = min(4, activeList.count - 1)
            for offset in 1...limit {
                upcoming.append(activeList[(idx + offset) % activeList.count])
            }
        }

        return WordSnapshot(
            date: date,
            entry: entry,
            box: srsBox(for: entry.conceptId, in: state),
            doneCount: doneCount,
            totalCount: deck.count,
            allDone: remaining.isEmpty,
            nextWords: upcoming,
            streak: state.streak,
            theme: themeOverride ?? state.theme,
            learnLang: state.learnLang,
            nativeLang: state.nativeLang
        )
    }

    // MARK: - Atomic Actions (safe for Widget AppIntents)
    public static func markWordKnownAndReload(_ conceptId: String) {
        var state = loadState()
        let deck = ensureDailyDeck(state: &state)
        let target = conceptId.isEmpty ? (deck.first?.conceptId ?? "") : conceptId
        if !target.isEmpty {
            promoteWord(target, state: &state)
            saveState(state)
            reloadWidgets()
        }
    }

    public static func advanceNextWordAndReload() {
        var state = loadState()
        _ = ensureDailyDeck(state: &state)
        state.manualOffset += 1
        saveState(state)
        reloadWidgets()
    }
}

/// Main-app reactive store wrapping VocabEngine.
@MainActor
public final class VocabStore: ObservableObject {
    @Published public var state: VocabState
    @Published public var currentSnapshot: WordSnapshot
    @Published public var deck: [VocabEntry] = []

    public init() {
        var loaded = VocabEngine.loadState()
        let currentDeck = VocabEngine.ensureDailyDeck(state: &loaded)
        let snap = VocabEngine.snapshot(state: &loaded)
        VocabEngine.saveState(loaded)
        self.state = loaded
        self.deck = currentDeck
        self.currentSnapshot = snap
    }

    public func refreshFromDisk() {
        var loaded = VocabEngine.loadState()
        let currentDeck = VocabEngine.ensureDailyDeck(state: &loaded)
        let snap = VocabEngine.snapshot(state: &loaded)
        self.state = loaded
        self.deck = currentDeck
        self.currentSnapshot = snap
    }

    private func commit(rebuildDeck: Bool = false) {
        let updatedDeck = VocabEngine.ensureDailyDeck(state: &state, forceRebuild: rebuildDeck)
        let snap = VocabEngine.snapshot(state: &state)
        VocabEngine.saveState(state)
        VocabEngine.reloadWidgets()
        self.deck = updatedDeck
        self.currentSnapshot = snap
    }

    public func setLearnLang(_ lang: AppLanguage) {
        guard lang != state.learnLang else { return }
        if lang == state.nativeLang {
            state.nativeLang = state.learnLang
        }
        state.learnLang = lang
        commit(rebuildDeck: true)
    }

    public func setNativeLang(_ lang: AppLanguage) {
        guard lang != state.nativeLang else { return }
        if lang == state.learnLang {
            state.learnLang = state.nativeLang
        }
        state.nativeLang = lang
        commit(rebuildDeck: true)
    }

    public func swapLanguages() {
        let oldLearn = state.learnLang
        state.learnLang = state.nativeLang
        state.nativeLang = oldLearn
        commit(rebuildDeck: true)
    }

    public func toggleKnown(_ conceptId: String) {
        if state.todayDone.contains(conceptId) {
            VocabEngine.demoteWord(conceptId, state: &state)
        } else {
            VocabEngine.promoteWord(conceptId, state: &state)
        }
        commit()
    }

    public func markKnown(_ conceptId: String) {
        VocabEngine.promoteWord(conceptId, state: &state)
        commit()
    }

    public func markUnknown(_ conceptId: String) {
        VocabEngine.demoteWord(conceptId, state: &state)
        commit()
    }

    public func nextWord() {
        state.manualOffset += 1
        commit()
    }

    public func toggleTopic(_ topic: VocabTopic) {
        if state.topics.contains(topic.rawValue) {
            if state.topics.count > 1 {
                state.topics.removeAll { $0 == topic.rawValue }
            }
        } else {
            state.topics.append(topic.rawValue)
        }
        commit(rebuildDeck: true)
    }

    public func setLevelGroup(_ group: LevelGroup) {
        state.levelGroup = group
        commit(rebuildDeck: true)
    }

    public func setDailyGoal(_ goal: Int) {
        state.dailyGoal = goal
        commit(rebuildDeck: true)
    }

    public func setInterval(_ minutes: Int) {
        state.intervalMin = minutes
        commit()
    }

    public func setTheme(_ theme: WidgetTheme) {
        state.theme = theme
        commit()
    }

    public func reshuffleToday() {
        commit(rebuildDeck: true)
    }

    public func addCustomWord(
        word: String,
        meaning: String,
        phonetic: String,
        example: String,
        exampleTranslation: String,
        emoji: String = ""
    ) {
        let trimmedWord = word.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedMeaning = meaning.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedWord.isEmpty, !trimmedMeaning.isEmpty else { return }

        let trimmedEmoji = emoji.trimmingCharacters(in: .whitespacesAndNewlines)
        let cid = "custom_\(trimmedWord.lowercased())_\(state.learnLang.rawValue)"
        let item = CustomVocabItem(
            conceptId: cid,
            learnLang: state.learnLang,
            nativeLang: state.nativeLang,
            word: trimmedWord,
            phonetic: phonetic.trimmingCharacters(in: .whitespacesAndNewlines),
            meaning: trimmedMeaning,
            example: example.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                ? trimmedWord
                : example.trimmingCharacters(in: .whitespacesAndNewlines),
            exampleTranslation: exampleTranslation.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                ? trimmedMeaning
                : exampleTranslation.trimmingCharacters(in: .whitespacesAndNewlines),
            level: "B1",
            emoji: trimmedEmoji.isEmpty ? nil : trimmedEmoji
        )

        state.customVocab.removeAll { $0.conceptId == cid }
        state.customVocab.insert(item, at: 0)
        if !state.todayWords.contains(cid) {
            state.todayWords.insert(cid, at: 0)
        }
        commit()
    }

    public func recordQuizAnswer(conceptId: String, correct: Bool) {
        state.quizTotal += 1
        if correct {
            state.quizCorrectTotal += 1
            VocabEngine.promoteWord(conceptId, state: &state)
        } else {
            VocabEngine.demoteWord(conceptId, state: &state)
        }
        commit()
    }

    public func resetProgress() {
        let prefix = "\(state.learnLang.rawValue):"
        state.srs = state.srs.filter { !$0.key.hasPrefix(prefix) }
        state.todayDone = []
        state.streak = 0
        state.lastActiveDate = ""
        state.quizCorrectTotal = 0
        state.quizTotal = 0
        commit(rebuildDeck: true)
    }

    public var allVocab: [VocabEntry] {
        VocabEngine.allEntries(for: state)
    }

    public var masteredCount: Int {
        VocabEngine.masteredCount(in: state)
    }

    public var quizAccuracy: Int {
        guard state.quizTotal > 0 else { return 0 }
        return Int(round(Double(state.quizCorrectTotal) / Double(state.quizTotal) * 100.0))
    }
}
