import Foundation
import FamilyControls
import DeviceActivity
import ManagedSettings

// Only configuration and opaque system tokens cross the host/monitor App Group.
// DeviceActivityReport does not share this file and never exports report data.
struct NativeLimit: Codable {
    let selection: FamilyActivitySelection
    let minutes: Int
    let activityName: String
    var activity: DeviceActivityName { DeviceActivityName(activityName) }
    static let event = DeviceActivityEvent.Name("retime.threshold")
}

enum NativeLimitStore {
    private static let group = "group.com.ebarbozadev.retime.dev"
    private static let key = "retime.limit.v1"
    static var defaults: UserDefaults? { UserDefaults(suiteName: group) }
    static var shield: ManagedSettingsStore { ManagedSettingsStore(named: .init("retime.voluntary")) }
    static func read() -> NativeLimit? {
        guard let bytes = defaults?.data(forKey: key) else { return nil }
        return try? JSONDecoder().decode(NativeLimit.self, from: bytes)
    }
    static func save(_ limit: NativeLimit) throws {
        guard let defaults = defaults else { throw NSError(domain: "ReTime.Config", code: 1) }
        defaults.set(try JSONEncoder().encode(limit), forKey: key)
    }
    static func stop() {
        let previous = read()
        defaults?.removeObject(forKey: key)
        if let previous = previous { DeviceActivityCenter().stopMonitoring([previous.activity]) }
        shield.clearAllSettings()
    }
}
