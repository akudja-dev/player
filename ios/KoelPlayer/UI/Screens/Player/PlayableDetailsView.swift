@preconcurrency import Shared
import SwiftUI

/// Artist and album information for songs; the description for episodes.
struct PlayableDetailsView: View {
    let playable: any Playable

    private enum Pane: String, CaseIterable {
        case artist = "Artist"
        case album = "Album"
    }

    @State private var pane = Pane.artist

    var body: some View {
        VStack(spacing: 0) {
            PlayableDetailsHeader(playable: playable)

            if let song = playable as? Song {
                SegmentedTabs(options: Pane.allCases, selection: $pane, title: \.rawValue)
                    .padding()

                switch pane {
                case .artist: ArtistBiography(artistId: song.artistId)
                case .album: AlbumInfoPane(song: song)
                }
            } else if let episode = playable as? Episode {
                ScrollView {
                    HTMLText(html: episode.description_)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding()
                }
            }
        }
        .presentationDragIndicator(.visible)
        .presentationDetents([.medium, .large])
        .presentationBackground(Color(uiColor: .systemBackground))
    }
}

/// The cover with the title and artist beside it, like Apple Music's sheets.
private struct PlayableDetailsHeader: View {
    let playable: any Playable

    var body: some View {
        HStack(spacing: RowLayout.artworkTextGap) {
            Artwork(url: playable.artworkUrl, size: 56)
            VStack(alignment: .leading, spacing: 2) {
                Text(playable.title)
                    .font(.headline)
                Text(playable.subtitle)
                    .foregroundStyle(.secondary)
            }
            .lineLimit(1)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .combine)
        .padding(.horizontal)
        .padding(.top, 28)
    }
}

/// The artist's biography, in the song details and the artist's Info sheet.
struct ArtistBiography: View {
    let artistId: String

    @Environment(AppModel.self) private var app
    @State private var biography: String?
    @State private var hasFailed = false

    var body: some View {
        InfoScroll(isLoading: biography == nil && !hasFailed, isEmpty: biography.map(PlainTextKt.plainText)?.isBlank ?? hasFailed, emptyTitle: "No artist information available.") {
            HTMLText(html: biography ?? "")
        }
        .task(id: artistId) {
            do {
                biography = try await app.core.mediaInfo.fetchForArtist(artistId: artistId).biography
            } catch {
                hasFailed = true
            }
        }
    }
}

private struct AlbumInfoPane: View {
    let song: Song

    @Environment(AppModel.self) private var app
    @State private var info: AlbumInfo?
    @State private var hasFailed = false

    var body: some View {
        InfoScroll(isLoading: info == nil && !hasFailed, isEmpty: info.map { $0.information.isBlank && $0.tracks.isEmpty } ?? hasFailed, emptyTitle: "No album information available.") {
            if let info {
                VStack(alignment: .leading, spacing: 20) {
                    if !info.information.isBlank {
                        HTMLText(html: info.information)
                    }
                    if !info.tracks.isEmpty {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Tracks").font(.headline)
                            ForEach(Array(info.tracks.enumerated()), id: \.offset) { index, track in
                                HStack {
                                    Text("\(index + 1)").monospacedDigit().foregroundStyle(.secondary)
                                    Text(track.title)
                                    Spacer()
                                    Text(Double(track.length).playbackTime).monospacedDigit().foregroundStyle(.secondary)
                                }
                                .font(.subheadline)
                            }
                        }
                    }
                }
            }
        }
        .task(id: song.albumId) {
            do {
                info = try await app.core.mediaInfo.fetchForAlbum(albumId: song.albumId)
            } catch {
                hasFailed = true
            }
        }
    }
}

private struct InfoScroll<Content: View>: View {
    let isLoading: Bool
    let isEmpty: Bool
    let emptyTitle: String
    @ViewBuilder let content: () -> Content

    var body: some View {
        if isLoading {
            ProgressView().frame(maxHeight: .infinity)
        } else if isEmpty {
            ContentUnavailableView(emptyTitle, systemImage: "info.circle")
        } else {
            ScrollView {
                content()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding()
            }
        }
    }
}
