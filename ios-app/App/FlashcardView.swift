import SwiftUI

struct FlashcardView: View {
    @EnvironmentObject private var store: VocabStore

    @State private var index = 0
    @State private var revealed = false

    private var cards: [VocabEntry] {
        let remaining = store.deck.filter { !store.state.todayDone.contains($0.conceptId) }
        return remaining.isEmpty ? store.deck : remaining
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 20) {
                if cards.isEmpty {
                    Text("Deck kosong.")
                        .foregroundStyle(.secondary)
                } else {
                    let card = cards[index % cards.count]

                    HStack {
                        Text("Kartu \((index % cards.count) + 1)/\(cards.count)")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.secondary)
                        Spacer()
                        Text("\(card.learnLang.shortCode)\u{2192}\(card.nativeLang.shortCode) \u{00B7} SRS Lv\(VocabEngine.srsBox(for: card.conceptId, in: store.state))")
                            .font(.caption.monospaced())
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(Color.white.opacity(0.08), in: Capsule())
                    }

                    VStack(spacing: 14) {
                        HStack {
                            Text("FLASHCARD \u{00B7} \(card.level)")
                                .font(.caption.weight(.bold))
                                .foregroundStyle(Color(red: 0.43, green: 0.91, blue: 0.72))
                            Spacer()
                            Button {
                                SpeechHelper.shared.speak(
                                    revealed ? "\(card.word). \(card.example)" : card.word,
                                    language: card.learnLang
                                )
                            } label: {
                                Image(systemName: "speaker.wave.2.circle.fill")
                                    .font(.title2)
                                    .foregroundStyle(.green)
                            }
                            .buttonStyle(.plain)
                        }

                        Spacer()

                        AppVisualBadge(visual: card.visual, size: 76)

                        Text(card.word)
                            .font(.system(size: 34, weight: .bold, design: .rounded))
                            .foregroundStyle(.white)
                            .minimumScaleFactor(0.6)
                            .lineLimit(2)
                            .multilineTextAlignment(.center)

                        Text(card.phonetic.isEmpty
                             ? card.pos
                             : "/\(card.phonetic)/ \u{00B7} \(card.pos)")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)

                        if revealed {
                            Divider().padding(.vertical, 6)

                            Text(card.meaning)
                                .font(.title2.bold())
                                .foregroundStyle(Color(red: 0.29, green: 0.87, blue: 0.50))
                                .multilineTextAlignment(.center)

                            Text("\"\(card.example)\"")
                                .font(.body)
                                .multilineTextAlignment(.center)
                                .padding(.top, 4)

                            if !card.exampleReading.isEmpty {
                                Text("(\(card.exampleReading))")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                                    .multilineTextAlignment(.center)
                            }

                            if !card.exampleTranslation.isEmpty {
                                Text("\u{21B3} \(card.exampleTranslation)")
                                    .font(.subheadline.italic())
                                    .foregroundStyle(.secondary)
                                    .multilineTextAlignment(.center)
                            }
                        } else {
                            Text("Tap kartu untuk lihat arti (\(card.nativeLang.shortName))")
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                                .padding(.top, 20)
                        }

                        Spacer()
                    }
                    .padding(24)
                    .frame(maxWidth: .infinity, minHeight: 340)
                    .background(
                        LinearGradient(
                            colors: [
                                Color(red: 0.04, green: 0.09, blue: 0.07),
                                Color(red: 0.07, green: 0.16, blue: 0.12),
                            ],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        in: RoundedRectangle(cornerRadius: 22, style: .continuous)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 22, style: .continuous)
                            .stroke(Color.white.opacity(0.12), lineWidth: 1)
                    )
                    .onTapGesture {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            revealed.toggle()
                        }
                    }

                    HStack(spacing: 12) {
                        Button {
                            store.markUnknown(card.conceptId)
                            advance()
                        } label: {
                            Label("Masih Lupa", systemImage: "arrow.counterclockwise")
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 13)
                                .background(Color.orange.opacity(0.22), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                                .foregroundStyle(.orange)
                        }
                        .buttonStyle(.plain)

                        Button {
                            store.markKnown(card.conceptId)
                            advance()
                        } label: {
                            Label("Sudah Hafal", systemImage: "checkmark")
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 13)
                                .background(Color.green, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                                .foregroundStyle(.white)
                        }
                        .buttonStyle(.plain)
                    }
                }
                Spacer()
            }
            .padding()
            .navigationTitle("Flashcard")
        }
    }

    private func advance() {
        revealed = false
        index += 1
    }
}
