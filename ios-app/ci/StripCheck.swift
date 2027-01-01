import Foundation
import CoreGraphics

@main
struct StripCheck {
    static func main() {
        let image = CGContext(data: nil, width: 600, height: 1200, bitsPerComponent: 8,
                              bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(),
                              bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!.makeImage()!
        func line(_ x: Int, _ y: Int) -> ComicLine {
            ComicLine(box: CGRect(x: x, y: y, width: 160, height: 90), source: "Hello!")
        }
        let lines = [line(380, 90), line(20, 80), line(90, 190), line(90, 1110)]
        let result = ComicPage(image: image, lines: lines).strips()
        precondition(result.map(\.captions.count) == [2, 1, 1])
        precondition(result[0].captions[0].id == lines[1].id)
        var offset = 0
        for strip in result {
            precondition(strip.id == offset && strip.pixels.width == image.width)
            for label in strip.captions {
                precondition(label.box.minY >= CGFloat(offset))
                precondition(label.box.maxY <= CGFloat(offset + strip.pixels.height))
            }
            offset += strip.pixels.height
        }
        precondition(offset == image.height)
        let empty = ComicPage(image: image, lines: []).strips()
        precondition(empty.count == 1 && empty[0].pixels.height == image.height)
        print("Passed: adjacent, stacked, bottom edge and empty page. Original rows preserved.")
    }
}
