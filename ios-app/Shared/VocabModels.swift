import Foundation

public enum AppLanguage: String, CaseIterable, Codable, Identifiable, Sendable {
    case en
    case id
    case ja
    case zh
    case ru
    case ar
    case de
    case fr
    case it
    case jv

    public var id: String { rawValue }

    public var displayName: String {
        switch self {
        case .en: return "Inggris (English)"
        case .id: return "Indonesia"
        case .ja: return "Jepang (\u{65E5}\u{672C}\u{8A9E})"
        case .zh: return "Mandarin (\u{4E2D}\u{6587})"
        case .ru: return "Rusia (\u{0420}\u{0443}\u{0441}\u{0441}\u{043A}\u{0438}\u{0439})"
        case .ar: return "Arab (\u{0627}\u{0644}\u{0639}\u{0631}\u{0628}\u{064A}\u{0629})"
        case .de: return "Jerman (Deutsch)"
        case .fr: return "Prancis (Fran\u{00E7}ais)"
        case .it: return "Italia (Italiano)"
        case .jv: return "Jawa (Ngoko)"
        }
    }

    public var shortName: String {
        switch self {
        case .en: return "Inggris"
        case .id: return "Indonesia"
        case .ja: return "Jepang"
        case .zh: return "Mandarin"
        case .ru: return "Rusia"
        case .ar: return "Arab"
        case .de: return "Jerman"
        case .fr: return "Prancis"
        case .it: return "Italia"
        case .jv: return "Jawa"
        }
    }

    public var shortCode: String {
        rawValue.uppercased()
    }

    public var flag: String {
        switch self {
        case .en: return "\u{1F1EC}\u{1F1E7}"
        case .id: return "\u{1F1EE}\u{1F1E9}"
        case .ja: return "\u{1F1EF}\u{1F1F5}"
        case .zh: return "\u{1F1E8}\u{1F1F3}"
        case .ru: return "\u{1F1F7}\u{1F1FA}"
        case .ar: return "\u{1F1F8}\u{1F1E6}"
        case .de: return "\u{1F1E9}\u{1F1EA}"
        case .fr: return "\u{1F1EB}\u{1F1F7}"
        case .it: return "\u{1F1EE}\u{1F1F9}"
        case .jv: return "\u{1F1EE}\u{1F1E9}"
        }
    }

    public var speechLocale: String {
        switch self {
        case .en: return "en-US"
        case .id: return "id-ID"
        case .ja: return "ja-JP"
        case .zh: return "zh-CN"
        case .ru: return "ru-RU"
        case .ar: return "ar-SA"
        case .de: return "de-DE"
        case .fr: return "fr-FR"
        case .it: return "it-IT"
        case .jv: return "id-ID"
        }
    }

    public var isRTL: Bool {
        self == .ar
    }
}

public enum VocabTopic: String, CaseIterable, Codable, Identifiable, Sendable {
    case daily
    case tech
    case academic
    case business
    case travel
    case emotions
    case custom

    public var id: String { rawValue }

    public var title: String {
        switch self {
        case .daily: return "Daily Life"
        case .tech: return "Technology"
        case .academic: return "Academic"
        case .business: return "Business"
        case .travel: return "Travel"
        case .emotions: return "Emotions"
        case .custom: return "Custom Words"
        }
    }

    public var subtitle: String {
        switch self {
        case .daily: return "Di rumah, belanja, keseharian"
        case .tech: return "Aplikasi, perangkat, internet"
        case .academic: return "Ujian, penelitian, bacaan"
        case .business: return "Rapat, email, kerja"
        case .travel: return "Bandara, hotel, wisata"
        case .emotions: return "Perasaan & relasi"
        case .custom: return "Kata buatanmu sendiri"
        }
    }

    public var icon: String {
        switch self {
        case .daily: return "cup.and.saucer.fill"
        case .tech: return "cpu.fill"
        case .academic: return "graduationcap.fill"
        case .business: return "briefcase.fill"
        case .travel: return "airplane"
        case .emotions: return "heart.fill"
        case .custom: return "star.fill"
        }
    }

    public static var selectable: [VocabTopic] {
        [.daily, .tech, .academic, .business, .travel, .emotions]
    }
}

public enum LevelGroup: String, CaseIterable, Codable, Identifiable, Sendable {
    case starter
    case intermediate
    case advanced

    public var id: String { rawValue }

    public var title: String {
        switch self {
        case .starter: return "Just starting (A1-C1)"
        case .intermediate: return "Intermediate (B1-C1)"
        case .advanced: return "I know it well (B2-C1)"
        }
    }

    public var levels: [String] {
        switch self {
        case .starter: return ["A1", "A2", "B1", "B2", "C1"]
        case .intermediate: return ["B1", "B2", "C1"]
        case .advanced: return ["B2", "C1"]
        }
    }

    public static func rank(_ level: String) -> Int {
        switch level {
        case "A1": return 1
        case "A2": return 2
        case "B1": return 3
        case "B2": return 4
        case "C1": return 5
        default: return 1
        }
    }
}

public enum WidgetTheme: String, CaseIterable, Codable, Identifiable, Sendable {
    case terminal
    case sticky
    case gradient
    case flashcard

    public var id: String { rawValue }

    public var title: String {
        switch self {
        case .terminal: return "Terminal"
        case .sticky: return "Sticky Note"
        case .gradient: return "Gradient"
        case .flashcard: return "Flashcard"
        }
    }

    public var subtitle: String {
        switch self {
        case .terminal: return "Terminal vibes"
        case .sticky: return "Catatan kuning di kulkas"
        case .gradient: return "Kartu ungu-pink modern"
        case .flashcard: return "Gelap minimalis hijau"
        }
    }
}

/// Curated visual illustration badge for each concept.
public struct WordVisual: Codable, Hashable, Sendable {
    public let e: String   // Emoji illustration
    public let sf: String  // Standard iOS SF Symbol name
    public let c: String   // Accent hex (6 chars)
    public let bg: String  // Dark tint background hex (6 chars)

    public init(e: String = "\u{2728}", sf: String = "sparkles", c: String = "4ADE80", bg: String = "0C291E") {
        self.e = e
        self.sf = sf
        self.c = c
        self.bg = bg
    }

    public static let defaultVisual = WordVisual()
}

/// Single-language representation of a concept.
public struct LangTerm: Codable, Hashable, Sendable {
    public let w: String   // Word in native script
    public let r: String   // Reading / phonetic / romaji / pinyin (may be empty)
    public let x: String   // Example sentence
    public let xr: String  // Example sentence reading for non-Latin scripts (may be empty)

    public init(w: String, r: String = "", x: String = "", xr: String = "") {
        self.w = w
        self.r = r
        self.x = x
        self.xr = xr
    }
}

/// Concept-based multi-language entry stored in vocab.json.
public struct VocabConcept: Codable, Identifiable, Hashable, Sendable {
    public let id: String
    public let topic: String
    public let level: String
    public let pos: String
    public let t: [String: LangTerm]
    public let v: WordVisual?

    public init(id: String, topic: String, level: String, pos: String, t: [String: LangTerm], v: WordVisual? = nil) {
        self.id = id
        self.topic = topic
        self.level = level
        self.pos = pos
        self.t = t
        self.v = v
    }

    public var visual: WordVisual { v ?? .defaultVisual }

    public var posLabel: String {
        switch pos {
        case "noun": return "kata benda"
        case "verb": return "kata kerja"
        case "adj": return "kata sifat"
        case "adv": return "kata keterangan"
        default: return pos
        }
    }

    public func resolve(learn: AppLanguage, native: AppLanguage) -> VocabEntry {
        let src = t[learn.rawValue] ?? t["en"] ?? LangTerm(w: id)
        let dst = t[native.rawValue] ?? t["id"] ?? t["en"] ?? LangTerm(w: id)
        return VocabEntry(
            conceptId: id,
            word: src.w,
            phonetic: src.r,
            pos: posLabel,
            meaning: dst.w,
            meaningPhonetic: dst.r,
            example: src.x,
            exampleReading: src.xr,
            exampleTranslation: dst.x,
            topic: topic,
            level: level,
            learnLang: learn,
            nativeLang: native,
            visual: visual
        )
    }
}

/// Resolved entry for the currently selected (learnLang -> nativeLang) pair.
public struct VocabEntry: Codable, Identifiable, Hashable, Sendable {
    public var id: String { conceptId }
    public let conceptId: String
    public let word: String
    public let phonetic: String
    public let pos: String
    public let meaning: String
    public let meaningPhonetic: String
    public let example: String
    public let exampleReading: String
    public let exampleTranslation: String
    public let topic: String
    public let level: String
    public let learnLang: AppLanguage
    public let nativeLang: AppLanguage
    public let visual: WordVisual

    public init(
        conceptId: String,
        word: String,
        phonetic: String,
        pos: String,
        meaning: String,
        meaningPhonetic: String = "",
        example: String,
        exampleReading: String = "",
        exampleTranslation: String,
        topic: String,
        level: String,
        learnLang: AppLanguage = .en,
        nativeLang: AppLanguage = .id,
        visual: WordVisual = .defaultVisual
    ) {
        self.conceptId = conceptId
        self.word = word
        self.phonetic = phonetic
        self.pos = pos
        self.meaning = meaning
        self.meaningPhonetic = meaningPhonetic
        self.example = example
        self.exampleReading = exampleReading
        self.exampleTranslation = exampleTranslation
        self.topic = topic
        self.level = level
        self.learnLang = learnLang
        self.nativeLang = nativeLang
        self.visual = visual
    }
}

/// User-added custom word bound to the language pair active when created.
public struct CustomVocabItem: Codable, Identifiable, Hashable, Sendable {
    public var id: String { conceptId }
    public let conceptId: String
    public let learnLang: AppLanguage
    public let nativeLang: AppLanguage
    public let word: String
    public let phonetic: String
    public let meaning: String
    public let example: String
    public let exampleTranslation: String
    public let level: String
    public let emoji: String?

    public init(
        conceptId: String,
        learnLang: AppLanguage,
        nativeLang: AppLanguage,
        word: String,
        phonetic: String,
        meaning: String,
        example: String,
        exampleTranslation: String,
        level: String = "B1",
        emoji: String? = nil
    ) {
        self.conceptId = conceptId
        self.learnLang = learnLang
        self.nativeLang = nativeLang
        self.word = word
        self.phonetic = phonetic
        self.meaning = meaning
        self.example = example
        self.exampleTranslation = exampleTranslation
        self.level = level
        self.emoji = emoji
    }

    public func toConcept() -> VocabConcept {
        let trimmedEmoji = emoji?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let customVisual = WordVisual(
            e: trimmedEmoji.isEmpty ? "\u{2728}" : trimmedEmoji,
            sf: "star.fill",
            c: "4ADE80",
            bg: "0C291E"
        )
        return VocabConcept(
            id: conceptId,
            topic: VocabTopic.custom.rawValue,
            level: level,
            pos: "custom",
            t: [
                learnLang.rawValue: LangTerm(w: word, r: phonetic, x: example, xr: ""),
                nativeLang.rawValue: LangTerm(w: meaning, r: "", x: exampleTranslation, xr: ""),
            ],
            v: customVisual
        )
    }
}

public struct SRSRecord: Codable, Hashable, Sendable {
    public var box: Int
    public var nextDue: String
    public var lastSeen: String

    public init(box: Int, nextDue: String, lastSeen: String) {
        self.box = box
        self.nextDue = nextDue
        self.lastSeen = lastSeen
    }
}

public struct VocabState: Codable, Sendable {
    public var learnLang: AppLanguage
    public var nativeLang: AppLanguage
    public var topics: [String]
    public var levelGroup: LevelGroup
    public var dailyGoal: Int
    public var intervalMin: Int
    public var theme: WidgetTheme
    public var srs: [String: SRSRecord]
    public var customVocab: [CustomVocabItem]
    public var todayDate: String
    public var todayWords: [String]
    public var todayDone: [String]
    public var manualOffset: Int
    public var streak: Int
    public var lastActiveDate: String
    public var quizCorrectTotal: Int
    public var quizTotal: Int

    public static let `default` = VocabState(
        learnLang: .en,
        nativeLang: .id,
        topics: [VocabTopic.daily.rawValue, VocabTopic.tech.rawValue, VocabTopic.academic.rawValue],
        levelGroup: .starter,
        dailyGoal: 15,
        intervalMin: 1,
        theme: .terminal,
        srs: [:],
        customVocab: [],
        todayDate: "",
        todayWords: [],
        todayDone: [],
        manualOffset: 0,
        streak: 0,
        lastActiveDate: "",
        quizCorrectTotal: 0,
        quizTotal: 0
    )
}

public struct WordSnapshot: Sendable {
    public let date: Date
    public let entry: VocabEntry
    public let box: Int
    public let doneCount: Int
    public let totalCount: Int
    public let allDone: Bool
    public let nextWords: [VocabEntry]
    public let streak: Int
    public let theme: WidgetTheme
    public let learnLang: AppLanguage
    public let nativeLang: AppLanguage

    public var pairBadge: String {
        "\(learnLang.shortCode)\u{2192}\(nativeLang.shortCode)"
    }
}
