@preconcurrency import Shared
import SwiftUI

/// The avatar in Home's toolbar: who is logged in, the media scan, Playback Settings, Remove All Downloads and Log out.
struct ProfileMenu: View {
    let user: User?

    @Environment(AppModel.self) private var app
    @State private var isConfirmingLogOut = false
    @State private var isConfirmingRemoveAllDownloads = false

    var body: some View {
        Menu {
            Section {
                Button("Playback settings", systemImage: "slider.vertical.3") {
                    app.sheet = .playbackSettings
                }
            } header: {
                if let user {
                    Text("\(user.name)\n\(user.email)")
                }
            }

            // Only a server that names its media folder to this user can be asked to scan it.
            if app.core.librarySync.canSync {
                Section {
                    let isScanning = app.librarySyncing.value.boolValue

                    Button(isScanning ? "Scanning media library…" : "Scan media library", systemImage: "magnifyingglass.circle") {
                        app.scanLibraryNow()
                    }
                    .disabled(isScanning)

                    Toggle("Sync on launch", isOn: Binding(
                        get: { app.syncsLibraryOnLaunch },
                        set: { app.setSyncsLibraryOnLaunch($0) },
                    ))
                }
            }

            Section {
                Button("Remove all downloads", systemImage: "arrow.down.circle.dotted", role: .destructive) {
                    isConfirmingRemoveAllDownloads = true
                }
                .disabled(app.downloadedIds.value.isEmpty)

                Button("Log out", systemImage: "rectangle.portrait.and.arrow.right", role: .destructive) {
                    isConfirmingLogOut = true
                }
            }
        } label: {
            avatar
        }
        .accessibilityLabel("Profile")
        .destructiveConfirmation("Log out?", isPresented: $isConfirmingLogOut, actionLabel: "Confirm") {
            Task { await app.logOut() }
        }
        .removeAllDownloadsConfirmation(isPresented: $isConfirmingRemoveAllDownloads)
    }

    @ViewBuilder
    private var avatar: some View {
        if let avatarUrl = user?.avatar {
            Artwork(url: avatarUrl, size: 30, isCircle: true)
        } else {
            Image(systemName: "person.crop.circle")
        }
    }
}
