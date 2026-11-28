# iOS portability matrix (documentação — nada de iOS implementado nesta rodada)

| Recurso | Android (hoje) | iOS futuro | Notas |
|---|---|---|---|
| Motor de análise (hoje Kotlin; core Rust planejado p/ FFI) | Sim | Reuso via UniFFI/C-ABI (core Rust) | contratos versionados em `docs/architecture/` |
| Interceptação de links (navegador padrão) | Sim (RoleManager + VIEW http/https) | **Sem equivalente genérico** | links universais, apps podem contornar; papel de navegador exige critérios Apple |
| QR/câmera/imagens/PDF | Sim (ZXing, BitmapFactory, SAF) | AVFoundation/Vision/PDFKit | viável, com permissões nativas |
| VPN/DNS local | Pendente (VpnService) | NetworkExtension + entitlements | algumas capacidades restritas a dispositivos supervisionados; revisão App Store 5.4 |
| Background updates | WorkManager 24h/12h | BGTaskScheduler, sem garantia de periodicidade | deltas assinados ajudam |
| i18n/TTS/acessibilidade | EN+PT-BR hoje; TalkBack | String Catalog, VoiceOver, Dynamic Type | catálogo semântico reutilizável |
| Compartilhar link p/ analisar | ACTION_SEND | Share Extension (limites de memória/tempo) | |
| Distribuição | APK via GitHub Releases/F-Droid (futuro) | App Store exige conta paga do desenvolvedor — **não assumimos custo agora** | |

Regra: Android continua mais capaz se o iOS restringir; não há paridade artificial prometida.
Referências: developer.apple.com/documentation/networkextension, App Store Review Guidelines 5.4 (VPN).
