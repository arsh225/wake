import AVFoundation
import Foundation

final class AlarmAudio {
    static let shared = AlarmAudio()

    private var player: AVAudioPlayer?

    private init() {}

    func start() {
        guard player == nil,
              let url = Bundle.main.url(forResource: "alarm", withExtension: "wav") else { return }
        try? AVAudioSession.sharedInstance().setCategory(.playback, options: [.duckOthers])
        try? AVAudioSession.sharedInstance().setActive(true)
        player = try? AVAudioPlayer(contentsOf: url)
        player?.numberOfLoops = -1
        player?.volume = 0.7
        player?.play()
    }

    func stop() {
        player?.stop()
        player = nil
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }
}
