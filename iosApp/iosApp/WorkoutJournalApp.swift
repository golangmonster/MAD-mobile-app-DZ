import SwiftUI
import Shared

@main
struct WorkoutJournalApp: App {
    var body: some Scene {
        WindowGroup {
            WorkoutJournalView()
                .ignoresSafeArea(.all)
        }
    }
}

private struct WorkoutJournalView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
