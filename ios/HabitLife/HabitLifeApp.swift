import SwiftUI

@main
struct HabitLifeApp: App {
    @StateObject private var updateService = AppUpdateService()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(updateService)
                .task {
                    await updateService.checkForUpdatesAsync()
                }
        }
    }
}
