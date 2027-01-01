import UIKit

extension ComicPage {
    // This built-in lesson demonstrates layout and speech without downloading models.
    @MainActor static func sample() -> ComicPage {
        let script = [
            ("Did you hear that?", "Kamu dengar itu?"),
            ("It's coming from the sky.", "Suaranya dari langit."),
            ("Look! A shooting star!", "Lihat! Bintang jatuh!"),
            ("Quick, make a wish!", "Cepat, buat permohonan!")
        ]
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        var lines = [ComicLine]()
        let art = UIGraphicsImageRenderer(size: CGSize(width: 780, height: 1680), format: format)
        let result = art.image { context in
            let g = context.cgContext
            let colors = [UIColor(red: 0.08, green: 0.13, blue: 0.27, alpha: 1).cgColor,
                          UIColor(red: 0.24, green: 0.39, blue: 0.51, alpha: 1).cgColor]
            if let sky = CGGradient(colorsSpace: CGColorSpaceCreateDeviceRGB(),
                                    colors: colors as CFArray, locations: [0, 1]) {
                g.drawLinearGradient(sky, start: .zero, end: CGPoint(x: 0, y: 1680), options: [])
            }
            for i in 0..<95 {
                let r = 2 + i % 5
                g.setFillColor(UIColor.white.withAlphaComponent(0.6).cgColor)
                g.fillEllipse(in: CGRect(x: (i * 311) % 780, y: (i * 179) % 1680, width: r, height: r))
            }
            for (i, pair) in script.enumerated() {
                let left = i.isMultiple(of: 2)
                let y = 420 * i
                let bubble = CGRect(x: left ? 36 : 174, y: y + 174, width: 570, height: 195)
                let tail = UIBezierPath()
                tail.move(to: CGPoint(x: left ? 462 : 318, y: y + 220))
                tail.addLine(to: CGPoint(x: left ? 552 : 228, y: y + 132))
                tail.addLine(to: CGPoint(x: left ? 530 : 250, y: y + 240))
                UIColor.white.setFill()
                tail.fill()
                UIBezierPath(ovalIn: bubble).fill()
                let style = NSMutableParagraphStyle()
                style.alignment = .center
                let attributes: [NSAttributedString.Key: Any] = [
                    .font: UIFont.boldSystemFont(ofSize: 39),
                    .foregroundColor: UIColor.black, .paragraphStyle: style
                ]
                (pair.0 as NSString).draw(in: bubble.insetBy(dx: 22, dy: 73), withAttributes: attributes)
                UIImage(named: "Savi")?.draw(in: CGRect(x: left ? 525 : 55, y: y + 12,
                                                         width: 195, height: 195))
                lines.append(ComicLine(box: bubble, source: pair.0, english: pair.0, meaning: pair.1))
            }
        }
        return ComicPage(image: result.cgImage!, lines: lines)
    }
}
