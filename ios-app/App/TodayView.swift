import SwiftUI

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

struct AppVisualBadge: View {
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

struct TodayView: View {
    @EnvironmentObject private var store: VocabStore
    @State private var showingAddWord = false
    @State private var showingLangPicker = false
    @State private var showingReader = false
    @State private var searchText = ""

    private var snap: WordSnapshot { store.currentSnapshot }

    private var filteredDeck: [VocabEntry] {
        if searchText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            return store.deck
        }
        let q = searchText.lowercased()
        return store.allVocab.filter {
            $0.word.lowercased().contains(q)
                || $0.meaning.lowercased().contains(q)
                || $0.phonetic.lowercased().contains(q)
        }
    }

    var body: some View {
        NavigationStack {
            List {
                if searchText.isEmpty {
                    Section {
                        Button { showingReader = true } label: {
                            HStack(spacing: 12) {
                                Image("Savi").resizable().scaledToFit().frame(width: 48, height: 48)
                                VStack(alignment: .leading, spacing: 3) {
                                    Text("Terjemahkan komik").font(.headline).foregroundStyle(.primary)
                                    Text("Belajar bahasa Inggris bersama Savi").font(.subheadline)
                                }
                                Spacer()
                                Image(systemName: "arrow.right")
                            }
                            .padding(.vertical, 6)
                        }
                        .listRowBackground(Color(hex: "12342E"))
                    }
                    Section {
                        heroCard
                            .listRowInsets(EdgeInsets())
                            .listRowBackground(Color.clear)
                    }
                }

                Section {
                    ForEach(filteredDeck) { item in
                        let isDone = store.state.todayDone.contains(item.conceptId)
                        let box = VocabEngine.srsBox(for: item.conceptId, in: store.state)
                        HStack(alignment: .top, spacing: 12) {
                            Button {
                                store.toggleKnown(item.conceptId)
                            } label: {
                                Image(systemName: isDone ? "checkmark.circle.fill" : "circle")
                                    .font(.title3)
                                    .foregroundStyle(isDone ? .green : .secondary)
                            }
                            .buttonStyle(.plain)

                            AppVisualBadge(visual: item.visual, size: 36)

                            VStack(alignment: .leading, spacing: 4) {
                                HStack(spacing: 6) {
                                    Text(item.word)
                                        .font(.headline)
                                        .foregroundStyle(isDone ? .green : .primary)
                                    if !item.phonetic.isEmpty {
                                        Text("/\(item.phonetic)/")
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                            .lineLimit(1)
                                    }
                                    Spacer()
                                    Text("\(item.level) \u{00B7} Lv\(box)")
                                        .font(.caption2.monospaced())
                                        .padding(.horizontal, 6)
                                        .padding(.vertical, 2)
                                        .background(Color.white.opacity(0.08), in: Capsule())
                                }

                                Text("\(item.meaning) (\(item.pos))")
                                    .font(.subheadline.weight(.medium))
                                    .foregroundStyle(Color(red: 0.29, green: 0.87, blue: 0.50))

                                Text(item.example)
                                    .font(.caption)
                                    .foregroundStyle(.primary.opacity(0.88))

                                if !item.exampleReading.isEmpty {
                                    Text("(\(item.exampleReading))")
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                }

                                if !item.exampleTranslation.isEmpty {
                                    Text("\u{21B3} \(item.exampleTranslation)")
                                        .font(.caption.italic())
                                        .foregroundStyle(.secondary)
                                }
                            }

                            Button {
                                SpeechHelper.shared.speak(item.word, language: item.learnLang)
                            } label: {
                                Image(systemName: "speaker.wave.2.fill")
                                    .font(.subheadline)
                                    .foregroundStyle(.secondary)
                                    .padding(6)
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(.vertical, 4)
                    }
                } header: {
                    HStack {
                        Text(searchText.isEmpty
                             ? "Deck Hari Ini (\(snap.doneCount)/\(snap.totalCount))"
                             : "Hasil Pencarian (\(filteredDeck.count))")
                        Spacer()
                        if store.state.streak > 0 {
                            Text("\u{1F525} \(store.state.streak) hari")
                                .foregroundStyle(.orange)
                        }
                    }
                }
            }
            .listStyle(.insetGrouped)
            .searchable(text: $searchText, prompt: "Cari dari \(store.allVocab.count) kosakata...")
            .navigationTitle("Sanvo")
            .fullScreenCover(isPresented: $showingReader) {
                if #available(iOS 18, *) {
                    ComicReaderView()
                } else {
                    NavigationStack {
                        ContentUnavailableView("Perlu iOS 18", systemImage: "character.book.closed",
                            description: Text("Perbarui iOS untuk menerjemahkan gambar komik dengan Savi."))
                            .toolbar { Button("Tutup") { showingReader = false } }
                    }
                }
            }
            #if DEBUG
            .onAppear {
                if ProcessInfo.processInfo.arguments.contains("-SaviDemo") { showingReader = true }
            }
            #endif
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        showingLangPicker = true
                    } label: {
                        Text("\(store.state.learnLang.flag) \(store.state.learnLang.shortCode) \u{2192} \(store.state.nativeLang.shortCode)")
                            .font(.caption.weight(.bold).monospaced())
                            .padding(.horizontal, 10)
                            .padding(.vertical, 5)
                            .background(Color.green.opacity(0.18), in: Capsule())
                            .foregroundStyle(Color(red: 0.29, green: 0.87, blue: 0.50))
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        showingAddWord = true
                    } label: {
                        Image(systemName: "plus.circle.fill")
                    }
                }
            }
            .sheet(isPresented: $showingAddWord) {
                AddCustomWordSheet()
            }
            .sheet(isPresented: $showingLangPicker) {
                LanguagePairSheet()
            }
        }
    }

    private var heroCard: some View {
        let e = snap.entry
        return VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 6) {
                Circle().fill(Color.red).frame(width: 10, height: 10)
                Circle().fill(Color.yellow).frame(width: 10, height: 10)
                Circle().fill(Color.green).frame(width: 10, height: 10)
                Text(snap.pairBadge)
                    .font(.caption.bold().monospaced())
                    .foregroundStyle(Color(red: 0.29, green: 0.87, blue: 0.50))
                    .padding(.leading, 4)
                Spacer()
                Text("words \(snap.doneCount)/\(snap.totalCount) \u{00B7} Lv\(snap.box)")
                    .font(.caption.monospaced())
                    .foregroundStyle(.secondary)
            }

            HStack(alignment: .center, spacing: 12) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(snap.allDone ? "~ % sanvo --done \u{2713}" : "~ % sanvo --\(e.learnLang.rawValue) --today")
                        .font(.caption.monospaced())
                        .foregroundStyle(.secondary)

                    HStack(spacing: 6) {
                        Text("> \(e.word)")
                            .font(.system(size: 25, weight: .bold, design: .monospaced))
                            .foregroundStyle(.white)
                            .minimumScaleFactor(0.62)
                            .lineLimit(1)
                        Button {
                            SpeechHelper.shared.speak("\(e.word). \(e.example)", language: e.learnLang)
                        } label: {
                            Image(systemName: "speaker.wave.2.circle.fill")
                                .font(.title2)
                                .foregroundStyle(Color(red: 0.29, green: 0.87, blue: 0.50))
                        }
                        .buttonStyle(.plain)
                    }

                    Text(e.phonetic.isEmpty
                         ? "# \(e.pos)  [\(e.level)]"
                         : "# \(e.phonetic)  [\(e.level) \u{00B7} \(e.pos)]")
                        .font(.subheadline.monospaced())
                        .foregroundStyle(.gray)

                    Text("// \(e.meaning)")
                        .font(.headline.monospaced())
                        .foregroundStyle(Color(red: 0.29, green: 0.87, blue: 0.50))
                }

                Spacer(minLength: 4)
                AppVisualBadge(visual: e.visual, size: 54)
            }

            VStack(alignment: .leading, spacing: 3) {
                Text("// \(e.example)")
                    .font(.footnote.monospaced())
                    .foregroundStyle(.white.opacity(0.92))
                if !e.exampleReading.isEmpty {
                    Text("// (\(e.exampleReading))")
                        .font(.caption.monospaced())
                        .foregroundStyle(Color(red: 0.55, green: 0.66, blue: 0.61))
                }
                if !e.exampleTranslation.isEmpty {
                    Text("// \u{21B3} \(e.exampleTranslation)")
                        .font(.footnote.monospaced())
                        .foregroundStyle(.gray)
                }
            }

            HStack(spacing: 10) {
                Button {
                    store.markKnown(e.conceptId)
                } label: {
                    Label("Hafal", systemImage: "checkmark")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(Color.green, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                        .foregroundStyle(.white)
                }
                .buttonStyle(.plain)

                Button {
                    store.nextWord()
                } label: {
                    Label("Next", systemImage: "arrow.right")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(Color.white.opacity(0.12), in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                        .foregroundStyle(.white)
                }
                .buttonStyle(.plain)
            }
            .padding(.top, 4)
        }
        .padding(18)
        .background(
            LinearGradient(
                colors: [
                    Color(red: 0.04, green: 0.05, blue: 0.07),
                    Color(red: 0.05, green: 0.12, blue: 0.10),
                    Color(red: 0.04, green: 0.06, blue: 0.08),
                ],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            ),
            in: RoundedRectangle(cornerRadius: 18, style: .continuous)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .stroke(Color.white.opacity(0.1), lineWidth: 1)
        )
    }
}

struct LanguagePairSheet: View {
    @EnvironmentObject private var store: VocabStore
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Form {
                Section("Atur Arah Bahasa") {
                    Picker("Bahasa yang Dipelajari", selection: Binding(
                        get: { store.state.learnLang },
                        set: { store.setLearnLang($0) }
                    )) {
                        ForEach(AppLanguage.allCases) { lang in
                            Text("\(lang.flag) \(lang.displayName)").tag(lang)
                        }
                    }

                    Picker("Bahasa Terjemahan", selection: Binding(
                        get: { store.state.nativeLang },
                        set: { store.setNativeLang($0) }
                    )) {
                        ForEach(AppLanguage.allCases) { lang in
                            Text("\(lang.flag) \(lang.displayName)").tag(lang)
                        }
                    }

                    Button {
                        store.swapLanguages()
                    } label: {
                        Label(
                            "Tukar Arah (\(store.state.nativeLang.shortName) \u{2192} \(store.state.learnLang.shortName))",
                            systemImage: "arrow.left.arrow.right"
                        )
                    }
                }

                Section("Preset Populer") {
                    presetRow(.en, .id)
                    presetRow(.id, .en)
                    presetRow(.ja, .id)
                    presetRow(.zh, .id)
                    presetRow(.ar, .id)
                    presetRow(.de, .id)
                    presetRow(.ru, .id)
                    presetRow(.fr, .id)
                    presetRow(.it, .id)
                    presetRow(.jv, .id)
                }
            }
            .navigationTitle("Pilih Bahasa")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Selesai") { dismiss() }
                }
            }
        }
    }

    private func presetRow(_ from: AppLanguage, _ to: AppLanguage) -> some View {
        let active = (store.state.learnLang == from && store.state.nativeLang == to)
        return Button {
            store.setLearnLang(from)
            store.setNativeLang(to)
        } label: {
            HStack {
                Text("\(from.flag) \(from.shortName) \u{2192} \(to.flag) \(to.shortName)")
                    .foregroundStyle(.primary)
                Spacer()
                if active {
                    Image(systemName: "checkmark.circle.fill").foregroundStyle(.green)
                }
            }
        }
    }
}

struct AddCustomWordSheet: View {
    @EnvironmentObject private var store: VocabStore
    @Environment(\.dismiss) private var dismiss

    @State private var word = ""
    @State private var meaning = ""
    @State private var phonetic = ""
    @State private var example = ""
    @State private var exampleTranslation = ""
    @State private var emoji = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("Kosakata Baru (\(store.state.learnLang.shortName) \u{2192} \(store.state.nativeLang.shortName))") {
                    TextField("Kata (\(store.state.learnLang.shortName))", text: $word)
                        .textInputAutocapitalization(.never)
                    TextField("Arti (\(store.state.nativeLang.shortName))", text: $meaning)
                    TextField("Cara baca / romaji / pinyin (opsional)", text: $phonetic)
                        .textInputAutocapitalization(.never)
                    TextField("Ikon / Emoji visual (opsional, cth: \u{2728})", text: $emoji)
                }
                Section("Contoh Kalimat (Opsional)") {
                    TextField("Kalimat (\(store.state.learnLang.shortName))", text: $example)
                    TextField("Terjemahan (\(store.state.nativeLang.shortName))", text: $exampleTranslation)
                }
            }
            .navigationTitle("Tambah Kata")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Batal") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Simpan") {
                        store.addCustomWord(
                            word: word,
                            meaning: meaning,
                            phonetic: phonetic,
                            example: example,
                            exampleTranslation: exampleTranslation,
                            emoji: emoji
                        )
                        dismiss()
                    }
                    .disabled(word.trimmingCharacters(in: .whitespaces).isEmpty || meaning.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }
}
