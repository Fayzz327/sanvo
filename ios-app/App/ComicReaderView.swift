import SwiftUI
import PhotosUI
import Translation

@available(iOS 18, *)
struct ComicReaderView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var language = ComicSource.english
    @State private var selection: [PhotosPickerItem] = []
    @State private var pages = [ComicPage]()
    @State private var requestID = UUID()
    @State private var status = ""
    @State private var problem = ""
    @State private var example = false
    @State private var showCaptions = true
    @State private var pass: Pass?
    private let mint = Color(hex: "8BFFD0")

    private enum Pass { case toEnglish, toIndonesian }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                HStack {
                    Picker("Bahasa komik", selection: $language) {
                        ForEach(ComicSource.allCases, id: \.self) { lang in
                            Text(lang.title).tag(lang)
                        }
                    }
                    .fixedSize(horizontal: true, vertical: false)
                    .tint(mint)
                    Image(systemName: "arrow.right").foregroundStyle(.secondary)
                    Text(language == .english ? "Indonesia" : "Inggris + Indonesia")
                        .font(.subheadline.weight(.medium))
                        .minimumScaleFactor(0.85)
                        .lineLimit(2)
                    Spacer(minLength: 0)
                    if !pages.isEmpty {
                        Button {
                            showCaptions.toggle()
                        } label: {
                            Image(systemName: showCaptions ? "captions.bubble.fill" : "captions.bubble")
                                .frame(width: 44, height: 44)
                        }
                        .accessibilityLabel(showCaptions ? "Sembunyikan arti" : "Tampilkan arti")
                    }
                }
                .padding(.horizontal, 12).frame(minHeight: 48)
                if example {
                    Text("Contoh tata letak • Terjemahan sudah disiapkan")
                        .font(.caption).foregroundStyle(mint).padding(.bottom, 10)
                }
                if !status.isEmpty {
                    HStack { ProgressView().controlSize(.small); Text(status).font(.subheadline) }
                        .padding(.bottom, 10)
                }
                if !problem.isEmpty {
                    VStack(spacing: 8) {
                        Text(problem).font(.footnote).multilineTextAlignment(.center)
                        Button("Coba lagi") { reset() }.font(.subheadline.bold())
                    }.padding()
                }
                if pages.isEmpty {
                    Spacer()
                    Image("Savi").resizable().scaledToFit().frame(height: 90)
                    Text("Baca komik bersama Savi")
                        .font(.title2.bold()).padding(.top, 14)
                    Text("Pilih bahasa lalu masukkan gambar komik. Savi menyisipkan arti di bawah dialog agar kamu bisa membaca teks aslinya.")
                        .multilineTextAlignment(.center).foregroundStyle(.secondary)
                        .padding(.horizontal, 28).padding(.top, 8)
                    if status.isEmpty {
                        Button("Lihat contoh") { sample() }.padding()
                    }
                    Spacer()
                } else {
                    ScrollView {
                        LazyVStack(spacing: 0) {
                            ForEach(pages) { page in
                                if showCaptions {
                                    ForEach(page.strips()) { strip in
                                        Image(decorative: strip.pixels, scale: 1)
                                            .resizable().scaledToFit()
                                        ForEach(strip.captions) { line in
                                            caption(line, width: page.image.width)
                                        }
                                    }
                                } else {
                                    Image(decorative: page.image, scale: 1).resizable().scaledToFit()
                                }
                            }
                        }
                    }
                    .id(requestID)
                }
                VStack(spacing: 6) {
                    PhotosPicker(selection: $selection, maxSelectionCount: 4,
                                 selectionBehavior: .ordered, matching: .images) {
                        Label(pages.isEmpty ? "Pilih gambar komik" : "Ganti gambar",
                              systemImage: "photo.on.rectangle")
                            .font(.headline).frame(maxWidth: .infinity).padding(.vertical, 4)
                    }
                    .buttonStyle(.borderedProminent).tint(mint).foregroundStyle(.black)
                    Text("Maksimal 4 gambar • Diproses di perangkat")
                        .font(.caption).foregroundStyle(.secondary)
                }
                .padding(14)
            }
            .background(Color(hex: "0A1013"))
            .navigationTitle("Komik • Savi")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button("Tutup") { dismiss() } }
            .onChange(of: selection) { _, _ in reset() }
            .onChange(of: language) { _, value in
                if !example || value != .english { reset() }
            }
            .task(id: requestID) { await scan(requestID) }
            .background {
                if let pass {
                    translationWorker(pass, id: requestID)
                        .id(requestID.uuidString + (pass == .toEnglish ? "en" : "id"))
                }
            }
            #if DEBUG
            .onAppear {
                if ProcessInfo.processInfo.arguments.contains("-SaviDemo") { sample() }
            }
            #endif
        }
        .preferredColorScheme(.dark).tint(mint)
    }

    private func caption(_ line: ComicLine, width: Int) -> some View {
        let x = line.box.midX / CGFloat(width)
        let align: HorizontalAlignment = x < 0.4 ? .leading : (x > 0.6 ? .trailing : .center)
        return HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                if !line.english.isEmpty {
                    Text(line.english).font(.subheadline.weight(.medium)).foregroundStyle(mint)
                } else {
                    Text(line.source).font(.subheadline)
                }
                if !line.meaning.isEmpty { Text(line.meaning).font(.body.bold()) }
            }
            .textSelection(.enabled)
            if !line.english.isEmpty {
                Button {
                    SpeechHelper.shared.speak(line.english, language: .en)
                } label: {
                    Image(systemName: "speaker.wave.2.fill").frame(width: 44, height: 44)
                }.accessibilityLabel("Dengarkan bahasa Inggris")
            }
        }
        .padding(.leading, 14).padding(.trailing, 4).padding(.vertical, 9)
        .background(Color(hex: "16362F"), in: RoundedRectangle(cornerRadius: 15))
        .frame(maxWidth: .infinity, alignment: Alignment(horizontal: align, vertical: .center))
        .padding(.horizontal, 12).padding(.vertical, 6)
    }

    private func reset() {
        requestID = UUID()
        example = false
        pass = nil
        problem = ""
        status = ""
        showCaptions = true
        pages = []
    }

    private func sample() {
        reset()
        example = true
        language = .english
        pages = [ComicPage.sample()]
    }

    private func scan(_ id: UUID) async {
        guard !example, !selection.isEmpty else { return }
        let source = language
        var result = [ComicPage]()
        var missed = 0
        for (index, item) in selection.enumerated() {
            guard id == requestID, !Task.isCancelled else { return }
            status = "Membaca gambar \(index + 1) dari \(selection.count)…"
            do {
                guard let data = try await item.loadTransferable(type: Data.self) else {
                    throw ComicPage.ReadError.invalidImage
                }
                result.append(try await ComicPage.read(data, language: source))
            } catch { missed += 1 }
        }
        guard id == requestID, !Task.isCancelled else { return }
        if missed > 0 { problem = "\(missed) gambar belum terbaca. Coba potong lebih dekat ke dialog." }
        pages = result
        status = ""
        if !pages.isEmpty {
            pass = source == .english ? .toIndonesian : .toEnglish
            status = "Menerjemahkan dialog…"
        }
    }

    private func translationWorker(_ step: Pass, id: UUID) -> some View {
        let toEnglish = step == .toEnglish
        let source = Locale.Language(identifier: toEnglish ? language.rawValue : "en")
        let target = Locale.Language(identifier: toEnglish ? "en" : "id")
        return Color.clear.frame(width: 1, height: 1)
            .translationTask(source: source, target: target) { session in
                do {
                    var translated = pages
                    var cache = [String: String]()
                    for p in translated.indices {
                        for i in translated[p].lines.indices {
                            try Task.checkCancellation()
                            let line = translated[p].lines[i]
                            let text = toEnglish ? line.source : line.english
                            if cache[text] == nil {
                                cache[text] = try await session.translate(text).targetText
                            }
                            if toEnglish { translated[p].lines[i].english = cache[text] ?? "" }
                            else { translated[p].lines[i].meaning = cache[text] ?? "" }
                        }
                    }
                    guard !Task.isCancelled, id == requestID else { return }
                    pages = translated
                    pass = toEnglish ? .toIndonesian : nil
                    if !toEnglish { status = "" }
                } catch {
                    guard !Task.isCancelled, id == requestID else { return }
                    status = ""
                    pass = nil
                    problem = "Terjemahan belum tersedia. Pastikan bahasa diunduh di aplikasi Terjemah dan coba di iPhone atau iPad."
                }
            }
    }
}
