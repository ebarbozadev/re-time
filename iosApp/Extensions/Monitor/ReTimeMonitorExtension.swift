import DeviceActivity
import FamilyControls
import ManagedSettings

final class ReTimeMonitorExtension: DeviceActivityMonitor {
    override func intervalDidStart(for activity: DeviceActivityName) {
        super.intervalDidStart(for: activity)
        guard NativeLimitStore.read()?.activity == activity else { return }
        NativeLimitStore.shield.clearAllSettings()
    }
    override func intervalDidEnd(for activity: DeviceActivityName) {
        super.intervalDidEnd(for: activity)
        guard NativeLimitStore.read()?.activity == activity else { return }
        NativeLimitStore.shield.clearAllSettings()
    }
    override func eventDidReachThreshold(_ event: DeviceActivityEvent.Name, activity: DeviceActivityName) {
        super.eventDidReachThreshold(event, activity: activity)
        guard AuthorizationCenter.shared.authorizationStatus == .approved,
              event == NativeLimit.event, let limit = NativeLimitStore.read(),
              limit.activity == activity, !limit.selection.applicationTokens.isEmpty else { return }
        NativeLimitStore.shield.shield.applications = limit.selection.applicationTokens
    }
}
