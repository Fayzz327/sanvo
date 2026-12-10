import SwiftUI

struct QuizQuestion: Identifiable {
    let id = UUID()
    let entry: VocabEntry
    let options: [String]
}

struct QuizView: View {
    @EnvironmentObject private var store: VocabStore

    @State private var questions: [QuizQuestion] = []
    @State private var currentIndex = 0
    @State private var selectedOption: String?
    @State private var score = 0
    @State private var finished = false

    private var pairKey: String {
        "\(store.state.learnLang.rawValue)-\(store.state.nativeLang.rawValue)"
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 20) {
                if questions.isEmpty {
                    ProgressView()
                        .onAppear(perform: startNewRound)
                } else if finished {
                    finishedView
                } else {
                    questionView(questions[currentIndex])
                }
            }
            .padding()
            .navigationTitle("Kuis (\(store.state.learnLang.shortCode)\u{2192}\(store.state.nativeLang.shortCode))")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Mulai Ulang", action: startNewRound)
                }
            }
            .onChange(of: pairKey) { _, _ in
                startNewRound()
            }
        }
    }

    private func questionView(_ q: QuizQuestion) -> some View {
        VStack(spacing: 18) {
            HStack {
                Text("Soal \(currentIndex + 1)/\(questions.count)")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.secondary)
                Spacer()
                Text("Skor: \(score)")
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(.green)
            }

            ProgressView(value: Double(currentIndex + 1), total: Double(questions.count))
                .tint(.green)

            VStack(spacing: 8) {
                Text("Apa arti dalam \(q.entry.nativeLang.shortName)?")
                    .font(.caption)
                    .foregroundStyle(.secondary)

                HStack(spacing: 8) {
                    Text(q.entry.word)
                        .font(.system(size: 30, weight: .bold, design: .rounded))
                        .minimumScaleFactor(0.6)
                        .lineLimit(1)
                    Button {
                        SpeechHelper.shared.speak(q.entry.word, language: q.entry.learnLang)
                    } label: {
                        Image(systemName: "speaker.wave.2.circle.fill")
                            .font(.title2)
                            .foregroundStyle(.green)
                    }
                    .buttonStyle(.plain)
                }

                Text(q.entry.phonetic.isEmpty
                     ? "\(q.entry.pos) [\(q.entry.level)]"
                     : "/\(q.entry.phonetic)/ \u{00B7} \(q.entry.pos) [\(q.entry.level)]")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity)
            .padding(22)
            .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 18, style: .continuous))

            VStack(spacing: 10) {
                ForEach(q.options, id: \.self) { opt in
                    Button {
                        guard selectedOption == nil else { return }
                        selectedOption = opt
                        let isRight = (opt == q.entry.meaning)
                        if isRight { score += 1 }
                        store.recordQuizAnswer(conceptId: q.entry.conceptId, correct: isRight)
                    } label: {
                        HStack {
                            Text(opt)
                                .font(.body.weight(.medium))
                                .multilineTextAlignment(.leading)
                            Spacer()
                            if let picked = selectedOption {
                                if opt == q.entry.meaning {
                                    Image(systemName: "checkmark.circle.fill").foregroundStyle(.green)
                                } else if opt == picked {
                                    Image(systemName: "xmark.circle.fill").foregroundStyle(.red)
                                }
                            }
                        }
                        .padding(14)
                        .frame(maxWidth: .infinity)
                        .background(optionBackground(opt: opt, answer: q.entry.meaning), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                    .buttonStyle(.plain)
                }
            }

            if selectedOption != nil {
                HStack(alignment: .top, spacing: 10) {
                    AppVisualBadge(visual: q.entry.visual, size: 44)
                    VStack(alignment: .leading, spacing: 4) {
                        Text("\"\(q.entry.example)\"")
                            .font(.footnote.weight(.medium))
                        if !q.entry.exampleReading.isEmpty {
                            Text("(\(q.entry.exampleReading))")
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                        if !q.entry.exampleTranslation.isEmpty {
                            Text("\u{21B3} \(q.entry.exampleTranslation)")
                                .font(.footnote.italic())
                                .foregroundStyle(.secondary)
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(12)
                .background(Color.white.opacity(0.05), in: RoundedRectangle(cornerRadius: 12, style: .continuous))

                Button {
                    if currentIndex + 1 < questions.count {
                        currentIndex += 1
                        selectedOption = nil
                    } else {
                        finished = true
                    }
                } label: {
                    Text(currentIndex + 1 < questions.count ? "Lanjut \u{2192}" : "Lihat Hasil")
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 13)
                        .background(Color.green, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .foregroundStyle(.white)
                }
                .buttonStyle(.plain)
            }

            Spacer()
        }
    }

    private func optionBackground(opt: String, answer: String) -> Color {
        guard let picked = selectedOption else {
            return Color.white.opacity(0.08)
        }
        if opt == answer { return Color.green.opacity(0.28) }
        if opt == picked { return Color.red.opacity(0.28) }
        return Color.white.opacity(0.05)
    }

    private var finishedView: some View {
        VStack(spacing: 16) {
            Spacer()
            Image(systemName: "trophy.fill")
                .font(.system(size: 56))
                .foregroundStyle(.yellow)
            Text("Selesai! Skor \(score)/\(questions.count)")
                .font(.title2.bold())
            Text("\u{1F525} Streak: \(store.state.streak) hari \u{00B7} Hafal (\(store.state.learnLang.shortCode)): \(store.masteredCount) kata")
                .font(.subheadline)
                .foregroundStyle(.secondary)
            Button {
                startNewRound()
            } label: {
                Text("Main Lagi (5 Soal)")
                    .font(.headline)
                    .padding(.horizontal, 28)
                    .padding(.vertical, 12)
                    .background(Color.green, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                    .foregroundStyle(.white)
            }
            .buttonStyle(.plain)
            Spacer()
        }
    }

    private func startNewRound() {
        let all = store.allVocab
        let pool = store.deck.shuffled().prefix(5)
        questions = pool.map { entry in
            var seen = Set<String>([entry.meaning.lowercased()])
            var distractors: [String] = []
            for candidate in all.shuffled() {
                let m = candidate.meaning
                if !m.isEmpty && seen.insert(m.lowercased()).inserted {
                    distractors.append(m)
                    if distractors.count == 3 { break }
                }
            }
            let opts = ([entry.meaning] + distractors).shuffled()
            return QuizQuestion(entry: entry, options: opts)
        }
        currentIndex = 0
        selectedOption = nil
        score = 0
        finished = false
    }
}
