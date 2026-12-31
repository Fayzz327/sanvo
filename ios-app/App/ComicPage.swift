import Foundation
import ImageIO
import Vision

enum ComicSource: String, CaseIterable {
    case english = "en-US", korean = "ko-KR", japanese = "ja-JP", chinese = "zh-Hans"

    var title: String {
        switch self {
        case .english: "Inggris"
        case .korean: "Korea"
        case .japanese: "Jepang"
        case .chinese: "Mandarin"
        }
    }
}

struct ComicLine: Identifiable {
    let id = UUID()
    var box: CGRect
    var source: String
    var english = ""
    var meaning = ""
}

struct ComicPage: Identifiable {
    let id = UUID()
    let image: CGImage
    var lines: [ComicLine]

    // Keep the original pixels in order. If two balloons share a row, insert
    // their captions after both, so no line is split or painted over.
    struct Strip: Identifiable {
        let id: Int
        let pixels: CGImage
        let captions: [ComicLine]
    }

    func strips() -> [Strip] {
        var strips = [Strip]()
        var top = 0
        var row = [ComicLine]()
        var bottom = 0
        func append(through end: Int) {
            guard end > top, let pixels = image.cropping(to: CGRect(
                x: 0, y: top, width: image.width, height: end - top)) else { return }
            strips.append(Strip(id: top, pixels: pixels, captions: row.sorted { $0.box.midX < $1.box.midX }))
            top = end
            row = []
        }
        for line in lines.sorted(by: { $0.box.minY < $1.box.minY }) {
            let y = Int(line.box.minY)
            if !row.isEmpty && y > bottom {
                append(through: min(bottom + image.width / 24, (bottom + y) / 2))
            }
            bottom = max(bottom, Int(ceil(line.box.maxY)))
            row.append(line)
        }
        if !row.isEmpty { append(through: min(image.height, bottom + image.width / 24)) }
        append(through: image.height)
        return strips
    }

    enum ReadError: Error { case invalidImage, noDialogue }

    static func read(_ data: Data, language: ComicSource) async throws -> ComicPage {
        try Task.checkCancellation()
        guard let source = CGImageSourceCreateWithData(data as CFData, nil),
              let image = CGImageSourceCreateThumbnailAtIndex(source, 0, [
                kCGImageSourceCreateThumbnailFromImageAlways: true,
                kCGImageSourceCreateThumbnailWithTransform: true,
                kCGImageSourceThumbnailMaxPixelSize: 3600
              ] as CFDictionary) else { throw ReadError.invalidImage }
        let request = VNRecognizeTextRequest()
        request.recognitionLevel = .accurate
        request.recognitionLanguages = [language.rawValue]
        request.usesLanguageCorrection = true
        request.minimumTextHeight = 0.006
        try VNImageRequestHandler(cgImage: image, options: [:]).perform([request])
        try Task.checkCancellation()
        let observations: [ComicLine] = (request.results ?? []).compactMap { item in
            guard let candidate = item.topCandidates(1).first, candidate.confidence >= 0.32,
                  candidate.string.rangeOfCharacter(from: .letters) != nil else { return nil }
            let rect = VNImageRectForNormalizedRect(item.boundingBox, image.width, image.height)
            let box = CGRect(x: rect.minX, y: CGFloat(image.height) - rect.maxY,
                             width: rect.width, height: rect.height).integral
            return ComicLine(box: box, source: candidate.string)
        }
        var groups = [ComicLine]()
        for line in observations.sorted(by: { $0.box.minY < $1.box.minY }) {
            let b = line.box
            let index = groups.indices.reversed().first { i in
                let a = groups[i].box
                let gap = b.minY - a.maxY
                let overlap = min(a.maxX, b.maxX) - max(a.minX, b.minX)
                return gap >= -0.35 * b.height && gap <= 0.78 * b.height
                    && overlap >= 0.58 * min(a.width, b.width)
                    && abs(a.midX - b.midX) < 0.42 * max(a.width, b.width)
            }
            if let i = index {
                groups[i].box = groups[i].box.union(b)
                let separator = language == .japanese || language == .chinese ? "" : " "
                groups[i].source += separator + line.source
            } else {
                groups.append(line)
            }
        }
        guard !groups.isEmpty else { throw ReadError.noDialogue }
        if language == .english {
            for i in groups.indices { groups[i].english = groups[i].source }
        }
        return ComicPage(image: image, lines: groups)
    }
}
