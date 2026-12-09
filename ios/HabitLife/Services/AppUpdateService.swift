import Foundation
import SwiftUI

enum AppUpdateCheckState: Equatable {
    case idle
    case checking
    case upToDate(currentVersion: String)
    case updateAvailable(currentVersion: String, latestVersion: String, storeURL: URL?)
    case error(message: String)
}

private struct ITunesLookupResponse: Decodable {
    let resultCount: Int
    let results: [ITunesAppEntry]
}

private struct ITunesAppEntry: Decodable {
    let version: String
    let trackViewUrl: String?
}

/// Asynchronous mobile app update service powered by Swift structured concurrency (`async`/`await`).
@MainActor
final class AppUpdateService: ObservableObject {
    @Published private(set) var state: AppUpdateCheckState = .idle

    private let bundleId: String
    private let currentVersion: String

    init(
        bundleId: String = Bundle.main.bundleIdentifier ?? "com.aistudio.ascend.habit",
        currentVersion: String = (Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String) ?? "1.0.1"
    ) {
        self.bundleId = bundleId
        self.currentVersion = currentVersion
    }

    func checkForUpdatesAsync() async {
        guard state != .checking else { return }
        state = .checking

        do {
            guard let url = URL(string: "https://itunes.apple.com/lookup?bundleId=\(bundleId)") else {
                state = .upToDate(currentVersion: currentVersion)
                return
            }

            var request = URLRequest(url: url)
            request.timeoutInterval = 10

            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                state = .error(message: "Unable to reach App Store update service.")
                return
            }

            let decoded = try JSONDecoder().decode(ITunesLookupResponse.self, from: data)
            guard let entry = decoded.results.first else {
                state = .upToDate(currentVersion: currentVersion)
                return
            }

            if Self.isNewerVersion(entry.version, than: currentVersion) {
                let storeURL = entry.trackViewUrl.flatMap(URL.init(string:))
                state = .updateAvailable(
                    currentVersion: currentVersion,
                    latestVersion: entry.version,
                    storeURL: storeURL
                )
            } else {
                state = .upToDate(currentVersion: currentVersion)
            }
        } catch is CancellationError {
            state = .idle
        } catch {
            state = .error(message: error.localizedDescription)
        }
    }

    nonisolated static func isNewerVersion(_ candidate: String, than installed: String) -> Bool {
        let candidateParts = candidate.split(separator: ".").compactMap { Int($0) }
        let installedParts = installed.split(separator: ".").compactMap { Int($0) }
        let count = max(candidateParts.count, installedParts.count)
        for idx in 0..<count {
            let lhs = idx < candidateParts.count ? candidateParts[idx] : 0
            let rhs = idx < installedParts.count ? installedParts[idx] : 0
            if lhs != rhs { return lhs > rhs }
        }
        return false
    }
}
