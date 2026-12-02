import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var store: VocabStore
    @State private var confirmReset = false

    private let dailyGoals = [5, 10, 15, 20]
    private let intervals = [1, 5, 10, 15, 30, 60]

    var body: some View {
        NavigationStack {
            Form {
                Section("Pasangan Bahasa (10 Bahasa)") {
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
                            "Tukar Arah (\(store.state.nativeLang.shortCode) \u{2192} \(store.state.learnLang.shortCode))",
                            systemImage: "arrow.left.arrow.right"
                        )
                    }
                }

                Section("Statistik Belajar (\(store.state.learnLang.shortName))") {
                    LabeledContent("Streak", value: "\u{1F525} \(store.state.streak) hari")
                    LabeledContent("Kata Hafal (SRS Lv1+)", value: "\(store.masteredCount) / \(store.allVocab.count)")
                    LabeledContent("Akurasi Kuis", value: "\(store.quizAccuracy)%")
                }

                Section("Tema Widget") {
                    Picker("Gaya Kartu", selection: Binding(
                        get: { store.state.theme },
                        set: { store.setTheme($0) }
                    )) {
                        ForEach(WidgetTheme.allCases) { theme in
                            Text("\(theme.title) \u{2014} \(theme.subtitle)").tag(theme)
                        }
                    }
                    .pickerStyle(.inline)
                }

                Section("Topik Kosakata") {
                    ForEach(VocabTopic.selectable) { topic in
                        let active = store.state.topics.contains(topic.rawValue)
                        Button {
                            store.toggleTopic(topic)
                        } label: {
                            HStack {
                                Image(systemName: topic.icon)
                                    .foregroundStyle(active ? .green : .secondary)
                                    .frame(width: 24)
                                VStack(alignment: .leading) {
                                    Text(topic.title)
                                        .foregroundStyle(.primary)
                                    Text(topic.subtitle)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                Spacer()
                                Image(systemName: active ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(active ? .green : .secondary)
                            }
                        }
                    }
                }

                Section("Level & Ritme") {
                    Picker("Level Kosakata", selection: Binding(
                        get: { store.state.levelGroup },
                        set: { store.setLevelGroup($0) }
                    )) {
                        ForEach(LevelGroup.allCases) { group in
                            Text(group.title).tag(group)
                        }
                    }

                    Picker("Target Kata / Hari", selection: Binding(
                        get: { store.state.dailyGoal },
                        set: { store.setDailyGoal($0) }
                    )) {
                        ForEach(dailyGoals, id: \.self) { count in
                            Text("\(count) kata / hari").tag(count)
                        }
                    }

                    Picker("Rotasi Kata di Widget", selection: Binding(
                        get: { store.state.intervalMin },
                        set: { store.setInterval($0) }
                    )) {
                        ForEach(intervals, id: \.self) { min in
                            Text(min == 1 ? "Continuous (tiap 1 menit)" : "Tiap \(min) menit").tag(min)
                        }
                    }
                }

                Section("Deck & Data") {
                    Button("Acak Ulang Deck Hari Ini") {
                        store.reshuffleToday()
                    }
                    Button("Reset Progres SRS (\(store.state.learnLang.shortName))", role: .destructive) {
                        confirmReset = true
                    }
                }
            }
            .navigationTitle("Pengaturan")
            .alert("Reset progres SRS \(store.state.learnLang.shortName)?", isPresented: $confirmReset) {
                Button("Batal", role: .cancel) {}
                Button("Ya, Reset", role: .destructive) {
                    store.resetProgress()
                }
            } message: {
                Text("Progres bahasa lain dan kata custom tetap aman.")
            }
        }
    }
}
