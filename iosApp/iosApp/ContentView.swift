import Shared
import SwiftUI

struct ContentView: View {
    private let greeting = Greeting().greet()

    var body: some View {
        Text(greeting)
    }
}

#Preview {
    ContentView()
}
