import ManagedSettings
import ManagedSettingsUI
import UIKit

final class ReTimeShieldConfiguration: ShieldConfigurationDataSource {
    private func configuration() -> ShieldConfiguration {
        ShieldConfiguration(backgroundBlurStyle: .systemMaterial,
            backgroundColor: UIColor(red: 248/255, green: 249/255, blue: 250/255, alpha: 1),
            icon: UIImage(systemName: "shield"),
            title: .init(text: "Limite atingido", color: .label),
            subtitle: .init(text: "Uma regra voluntária do Re:Time restringe este aplicativo. Você pode revisar a regra no Re:Time.", color: .secondaryLabel),
            primaryButtonLabel: .init(text: "Voltar", color: .white),
            primaryButtonBackgroundColor: UIColor(red: 53/255, green: 89/255, blue: 219/255, alpha: 1),
            secondaryButtonLabel: nil)
    }
    override func configuration(shielding application: Application) -> ShieldConfiguration { configuration() }
    override func configuration(shielding application: Application, in category: ActivityCategory) -> ShieldConfiguration { configuration() }
    override func configuration(shielding webDomain: WebDomain) -> ShieldConfiguration { configuration() }
    override func configuration(shielding webDomain: WebDomain, in category: ActivityCategory) -> ShieldConfiguration { configuration() }
}
