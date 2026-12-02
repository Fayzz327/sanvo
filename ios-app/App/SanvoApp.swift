import SwiftUI

enum AppTab: Hashable {
    case today
    case quiz
    case flashcard
    case settings
}

@main
struct SanvoApp: App {
    @StateObject private var store = VocabStore()
    @State private var selectedTab: AppTab = .today
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            TabView(selection: $selectedTab) {
                TodayView()
                    .tabItem {
                        Label("Belajar", systemImage: "terminal.fill")
                    }
                    .tag(AppTab.today)

                QuizView()
                    .tabItem {
                        Label("Kuis", systemImage: "bolt.fill")
                    }
                    .tag(AppTab.quiz)

                FlashcardView()
                    .tabItem {
                        Label("Flashcard", systemImage: "rectangle.on.rectangle.angled")
                    }
                    .tag(AppTab.flashcard)

                SettingsView()
                    .tabItem {
                        Label("Menu", systemImage: "slider.horizontal.3")
                    }
                    .tag(AppTab.settings)
            }
            .environmentObject(store)
            .preferredColorScheme(.dark)
            .tint(Color(red: 0.29, green: 0.87, blue: 0.50))
            .onOpenURL { url in
                guard url.scheme == "sanvo" else { return }
                store.refreshFromDisk()
                switch url.host {
                case "quiz":
                    selectedTab = .quiz
                case "settings", "menu":
                    selectedTab = .settings
                case "flashcard":
                    selectedTab = .flashcard
                default:
                    selectedTab = .today
                }
            }
            .onChange(of: scenePhase) { _, newPhase in
                if newPhase == .active {
                    store.refreshFromDisk()
                }
            }
        }
    }
}
