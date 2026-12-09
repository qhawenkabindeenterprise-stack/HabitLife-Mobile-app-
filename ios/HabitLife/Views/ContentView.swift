import SwiftUI

struct ContentView: View {
    @EnvironmentObject private var updateService: AppUpdateService
    @State private var blockedDomains: [String] = []
    @State private var newDomainInput: String = ""
    @State private var urlToVisit: String = ""
    @State private var activeBlockedUrl: String? = nil
    @State private var kickoutSeconds: Int = 20

    var body: some View {
        NavigationStack {
            List {
                Section("App Updates (Async)") {
                    HStack {
                        updateStatusLabel
                        Spacer()
                        Button("Check") {
                            Task { await updateService.checkForUpdatesAsync() }
                        }
                        .buttonStyle(.borderedProminent)
                    }
                }

                Section("Website Blocklist (20s Kick-Out)") {
                    HStack {
                        TextField("Add domain (e.g. instagram.com)", text: $newDomainInput)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                        Button("Block") {
                            let clean = normalizeHost(newDomainInput)
                            if !clean.isEmpty && !blockedDomains.contains(clean) {
                                blockedDomains.insert(clean, at: 0)
                                newDomainInput = ""
                            }
                        }
                    }

                    ForEach(blockedDomains, id: \.self) { domain in
                        HStack {
                            Text(domain)
                            Spacer()
                            Button("Remove", role: .destructive) {
                                blockedDomains.removeAll { $0 == domain }
                            }
                        }
                    }

                    HStack {
                        TextField("Visit URL", text: $urlToVisit)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                        Button("Go") {
                            let host = normalizeHost(urlToVisit)
                            if blockedDomains.contains(where: { host == $0 || host.hasSuffix(".\($0)") }) {
                                kickoutSeconds = 20
                                activeBlockedUrl = urlToVisit
                            }
                        }
                    }
                }

                Section("Payments & Subscription") {
                    LabeledContent("Last Payment", value: "Yesterday • R20 / month (PayFast)")
                    LabeledContent("Status", value: "SUCCESS • 30-day cycle active")
                }
            }
            .navigationTitle("Habit Life")
            .fullScreenCover(item: Binding(
                get: { activeBlockedUrl.map { BlockedItem(url: $0) } },
                set: { activeBlockedUrl = $0?.url }
            )) { item in
                VStack(spacing: 18) {
                    Image(systemName: "hand.raised.slash.fill")
                        .font(.system(size: 48))
                        .foregroundStyle(.red)
                    Text("URL Access Blocked")
                        .font(.title2.bold())
                    Text("Kicking you out in \(kickoutSeconds)s")
                        .font(.largeTitle.monospacedDigit().bold())
                    Text("Remove this domain from the blocklist to regain access: \(item.url)")
                        .multilineTextAlignment(.center)
                        .foregroundStyle(.secondary)
                    Button("Leave Blocked URL Now") {
                        activeBlockedUrl = nil
                    }
                    .buttonStyle(.borderedProminent)
                }
                .padding()
                .task(id: item.url) {
                    while kickoutSeconds > 0 && activeBlockedUrl != nil {
                        try? await Task.sleep(for: .seconds(1))
                        kickoutSeconds -= 1
                    }
                    activeBlockedUrl = nil
                }
            }
        }
    }

    @ViewBuilder
    private var updateStatusLabel: some View {
        switch updateService.state {
        case .idle:
            Text("Ready to check updates")
        case .checking:
            HStack(spacing: 8) {
                ProgressView()
                Text("Checking asynchronously...")
            }
        case .upToDate(let current):
            Text("Up to date (v\(current))")
                .foregroundStyle(.green)
        case .updateAvailable(_, let latest, let storeURL):
            if let storeURL {
                Link("Update v\(latest) available", destination: storeURL)
                    .foregroundStyle(.blue)
            } else {
                Text("Update v\(latest) available")
            }
        case .error(let msg):
            Text(msg).foregroundStyle(.orange)
        }
    }

    private func normalizeHost(_ raw: String) -> String {
        var host = raw.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        host = host.replacingOccurrences(of: "https://", with: "")
            .replacingOccurrences(of: "http://", with: "")
        if let slash = host.firstIndex(of: "/") {
            host = String(host[..<slash])
        }
        if host.hasPrefix("www.") {
            host = String(host.dropFirst(4))
        }
        return host
    }
}

private struct BlockedItem: Identifiable {
    let url: String
    var id: String { url }
}
