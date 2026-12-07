import SwiftUI
import FamilyControls
import DeviceActivity
import ManagedSettings
import ReTimeShared

@main
struct ReTimeIOSApp: App {
    var body: some Scene {
        WindowGroup { ReTimeNativeRoot() }
    }
}

@MainActor
final class ScreenTimeCoordinator: ObservableObject {
    @Published var authorized = false
    @Published var selection = FamilyActivitySelection()
    @Published var minutes = 30
    @Published var active = false
    @Published var message: String?
    private let center = DeviceActivityCenter()

    func refresh() {
        authorized = AuthorizationCenter.shared.authorizationStatus == .approved
        if !authorized {
            NativeLimitStore.stop()
            active = false
        } else if let saved = NativeLimitStore.read() {
            active = center.activities.contains(saved.activity)
        } else {
            active = false
        }
    }
    func load() {
        refresh()
        if authorized, let saved = NativeLimitStore.read() {
            selection = saved.selection
            minutes = saved.minutes
        }
    }
    func authorize() async {
        do {
            try await AuthorizationCenter.shared.requestAuthorization(for: .individual)
            load()
            message = authorized ? "Autorização individual concedida." : "A autorização não está disponível."
        } catch {
            message = "Não foi possível autorizar o Tempo de Uso. Confira os ajustes e o entitlement."
        }
    }
    func start() {
        guard AuthorizationCenter.shared.authorizationStatus == .approved else {
            message = "Autorize o Tempo de Uso primeiro."; return
        }
        guard !selection.applicationTokens.isEmpty, selection.categoryTokens.isEmpty, selection.webDomainTokens.isEmpty else {
            message = "Nesta prova de conceito, selecione apenas aplicativos específicos."; return
        }
        guard (1...720).contains(minutes) else { return }
        NativeLimitStore.stop()
        let limit = NativeLimit(selection: selection, minutes: minutes, activityName: "retime." + UUID().uuidString)
        let schedule = DeviceActivitySchedule(intervalStart: DateComponents(hour: 0, minute: 0),
                                             intervalEnd: DateComponents(hour: 23, minute: 59), repeats: true)
        let event = DeviceActivityEvent(applications: selection.applicationTokens, threshold: DateComponents(minute: minutes))
        do {
            try NativeLimitStore.save(limit)
            try center.startMonitoring(limit.activity, during: schedule, events: [NativeLimit.event: event])
            active = center.activities.contains(limit.activity)
            message = active ? "Monitoramento solicitado ao sistema. O bloqueio depende dos callbacks nativos." : "O monitor não foi confirmado pelo sistema."
        } catch {
            NativeLimitStore.stop(); active = false
            message = "O agendamento falhou. Nenhum bloqueio do Re:Time foi mantido."
        }
    }
    func stop() {
        NativeLimitStore.stop(); active = false
        message = "Agendamento removido e configurações de bloqueio limpas."
    }
}

private let accent = Color(red: 53/255.0, green: 89/255.0, blue: 219/255.0)

struct ReTimeNativeRoot: View {
    @StateObject private var model = ScreenTimeCoordinator()
    @Environment(\.scenePhase) private var scenePhase
    @State private var picker = false
    @State private var confirm = false
    @State private var period = 0
    @State private var sharedPreview = false

    var body: some View {
        TabView {
            reportPage(days: 1, title: "Hoje")
                .tabItem { Label("Início", systemImage: "house") }
            NavigationStack {
                List {
                    Section("Aplicativos selecionados") {
                        Text("A Apple apresenta os aplicativos no seletor do sistema. O Re:Time não enumera livremente os apps instalados.")
                        Text("Selecionados: " + String(model.selection.applicationTokens.count))
                        Button("Selecionar aplicativos") { picker = true }.disabled(!model.authorized)
                        Text("Selecione apenas apps não essenciais. Nesta POC não há bloqueio de categorias inteiras.")
                            .font(.footnote).foregroundStyle(.secondary)
                    }
                }.navigationTitle("Aplicativos")
            }.tabItem { Label("Apps", systemImage: "square.grid.2x2") }
            NavigationStack {
                List {
                    Section("Limite coletivo diário — experimental") {
                        Stepper("Minutos: " + String(model.minutes), value: $model.minutes, in: 1...720)
                        Button("Aplicar limite aos apps selecionados") { confirm = true }.disabled(!model.authorized || model.selection.applicationTokens.isEmpty)
                        Button("Remover agendamento e bloqueios", role: .destructive) { model.stop() }
                        Text(model.active ? "Monitor solicitado ao sistema" : "Nenhum monitor confirmado")
                        Text("O contador começa ao configurar o monitor. O intervalo nativo vai de 00:00 a 23:59. Alterar a regra reinicia a POC.").font(.footnote).foregroundStyle(.secondary)
                    }
                    if let message = model.message { Section("Estado") { Text(message) } }
                }.navigationTitle("Controle")
            }.tabItem { Label("Controle", systemImage: "shield") }
            NavigationStack {
                VStack {
                    Picker("Período", selection: $period) {
                        Text("Dia").tag(0); Text("Semana").tag(1); Text("Mês").tag(2)
                    }.pickerStyle(.segmented).padding(.horizontal, 20)
                    nativeReport(days: period == 0 ? 1 : period == 1 ? 7 : 30)
                }.navigationTitle("Análises")
            }.tabItem { Label("Análises", systemImage: "chart.bar.xaxis") }
            NavigationStack {
                List {
                    Section("Permissões") {
                        Text(model.authorized ? "Tempo de Uso autorizado" : "Tempo de Uso não autorizado")
                        Button("Solicitar autorização individual") { Task { await model.authorize() } }
                        Button("Remover restrições", role: .destructive) { model.stop() }
                        if let message = model.message { Text(message).font(.footnote) }
                    }
                    Section("Privacidade") {
                        Text("Relatórios são renderizados dentro da extensão isolada. Não exportamos os dados do Tempo de Uso nem os transferimos ao banco compartilhado.")
                        Text("Conta e sincronização indisponíveis nesta revisão.")
                        Button("Ver base Compose compartilhada") { sharedPreview = true }
                    }
                }.navigationTitle("Ajustes")
            }.tabItem { Label("Ajustes", systemImage: "gearshape") }
        }
        .tint(accent)
        .familyActivityPicker(isPresented: $picker, selection: $model.selection)
        .confirmationDialog("Ativar limite voluntário?", isPresented: $confirm, titleVisibility: .visible) {
            Button("Confirmar limite") { model.start() }
            Button("Cancelar", role: .cancel) {}
        } message: {
            Text("Selecione somente apps não essenciais. Você pode remover as restrições no Re:Time ou revogar a autorização no sistema.")
        }
        .sheet(isPresented: $sharedPreview) { SharedComposeView().ignoresSafeArea(.keyboard) }
        .onAppear { model.load() }
        .onChange(of: scenePhase) { phase in if phase == .active { model.refresh() } }
    }

    private func reportPage(days: Int, title: String) -> some View {
        NavigationStack { nativeReport(days: days).navigationTitle(title) }
    }
    @ViewBuilder private func nativeReport(days: Int) -> some View {
        if model.authorized {
            let now = Date()
            let today = Calendar.current.startOfDay(for: now)
            let from = Calendar.current.date(byAdding: .day, value: -(days-1), to: today) ?? today
            let range = DateInterval(start: from, end: max(now, from.addingTimeInterval(1)))
            let filter = DeviceActivityFilter(segment: days == 1 ? .hourly(during: range) : .daily(during: range))
            DeviceActivityReport(DeviceActivityReport.Context("retime.summary"), filter: filter)
                .padding(.horizontal, 16)
        } else {
            VStack(alignment: .leading, spacing: 16) {
                Text("—").font(.system(size: 36, weight: .bold)).monospacedDigit()
                Text("Autorize o Tempo de Uso para visualizar os dados disponibilizados pelo iOS.")
                Button("Autorizar") { Task { await model.authorize() } }.buttonStyle(.borderedProminent)
                Spacer()
            }.padding(20)
        }
    }
}

private struct SharedComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController { MainViewControllerKt.MainViewController() }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
