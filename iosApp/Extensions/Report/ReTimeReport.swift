import DeviceActivity
import SwiftUI
import ManagedSettings

private let accent = Color(red: 53/255.0, green: 89/255.0, blue: 219/255.0)

private struct SegmentSummary: Identifiable {
    let id = UUID()
    let date: Date
    let duration: TimeInterval
}
private struct AppSummary: Identifiable {
    let id = UUID()
    let name: String
    var duration: TimeInterval
    var pickups: Int
    var notifications: Int
}
private struct Summary {
    var segments: [SegmentSummary] = []
    var apps: [AppSummary] = []
    var pickupsWithoutApp = 0
    var duration: TimeInterval { segments.reduce(0) { $0 + $1.duration } }
    var notifications: Int { apps.reduce(0) { $0 + $1.notifications } }
    var pickups: Int { pickupsWithoutApp + apps.reduce(0) { $0 + $1.pickups } }
}

@main
struct ReTimeReportExtension: DeviceActivityReportExtension {
    var body: some DeviceActivityReportScene {
        SummaryScene { summary in SummaryView(summary: summary) }
    }
}

private struct SummaryScene: DeviceActivityReportScene {
    let context = DeviceActivityReport.Context("retime.summary")
    let content: (Summary) -> SummaryView

    // Report data remains in this extension. No App Groups, network, files, or analytics export.
    func makeConfiguration(representing data: DeviceActivityResults<DeviceActivityData>) async -> Summary {
        var summary = Summary()
        var identified: [ApplicationToken: AppSummary] = [:]
        var unknown: [AppSummary] = []
        for await device in data {
            for await segment in device.activitySegments {
                summary.segments.append(SegmentSummary(date: segment.dateInterval.start, duration: segment.totalActivityDuration))
                summary.pickupsWithoutApp += segment.totalPickupsWithoutApplicationActivity
                for await category in segment.categories {
                    for await app in category.applications {
                        let name = app.application.localizedDisplayName ?? "Aplicativo não identificado"
                        if let token = app.application.token {
                            var existing = identified[token] ?? AppSummary(name: name, duration: 0, pickups: 0, notifications: 0)
                            existing.duration += app.totalActivityDuration
                            existing.pickups += app.numberOfPickups
                            existing.notifications += app.numberOfNotifications
                            identified[token] = existing
                        } else {
                            unknown.append(AppSummary(name: name, duration: app.totalActivityDuration, pickups: app.numberOfPickups, notifications: app.numberOfNotifications))
                        }
                    }
                }
            }
        }
        summary.apps = (Array(identified.values) + unknown).sorted { $0.duration > $1.duration }
        summary.segments.sort { $0.date < $1.date }
        return summary
    }
}
private func durationLabel(_ seconds: TimeInterval) -> String {
    let minutes = Int(max(0,seconds)/60)
    return minutes >= 60 ? String(minutes/60)+"h "+String(minutes%60)+"min" : String(minutes)+"min"
}
private struct SummaryView: View {
    let summary: Summary
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                Text("Tempo disponibilizado pelo iOS").font(.subheadline).foregroundStyle(.secondary)
                Text(summary.segments.isEmpty ? "—" : durationLabel(summary.duration))
                    .font(.system(size: 36, weight: .bold)).monospacedDigit()
                if summary.segments.isEmpty {
                    Text("Nenhum segmento disponibilizado pelo sistema.").foregroundStyle(.secondary)
                } else {
                    let maximum = max(1, summary.segments.map(\.duration).max() ?? 1)
                    HStack(alignment: .bottom, spacing: 3) {
                        ForEach(summary.segments) { segment in
                            RoundedRectangle(cornerRadius: 2).fill(accent)
                                .frame(height: CGFloat(segment.duration/maximum)*100+1)
                                .accessibilityLabel(segment.date.formatted()+": "+durationLabel(segment.duration))
                        }
                    }.frame(height: 110, alignment: .bottom)
                    HStack {
                        tile("Retiradas / pickups", value: String(summary.pickups))
                        tile("Notificações de apps", value: String(summary.notifications))
                    }
                    Text("Pickups não equivalem aos desbloqueios do Android.").font(.caption).foregroundStyle(.secondary)
                    Text("Apps mais utilizados").font(.headline)
                    ForEach(summary.apps.prefix(40)) { app in
                        HStack {
                            Text(app.name).font(.subheadline).lineLimit(2)
                            Spacer()
                            Text(durationLabel(app.duration)).font(.subheadline).monospacedDigit()
                        }
                        Divider()
                    }
                }
            }.frame(maxWidth: .infinity, alignment: .leading).padding(12)
        }
    }
    private func tile(_ title: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(title).font(.caption).foregroundStyle(.secondary)
            Text(value).font(.title2.bold()).monospacedDigit()
        }.frame(maxWidth: .infinity, alignment: .leading).padding(12)
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.secondary.opacity(0.25)))
    }
}
