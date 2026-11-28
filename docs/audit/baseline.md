# Baseline audit — 2026-11-28 (HEAD: master @ 4d969b7 → v0.4.0 em andamento)

Ambiente: VM Linux aarch64, **sem Android SDK/NDK local** — build Android ocorre só no CI (GitHub Actions, ~2 min). Java 21 presente (keytool OK). Rust core testado localmente.

## Estado verificado no HEAD

| Item | Estado | Evidência |
|---|---|---|
| Branch/remoto | `master` → github.com/rodrigo73garcia/securelink-android (público) | `git remote -v` |
| Tags/releases | v0.1.0…v0.3.2; v0.3.2 = release **assinada** (CN=SecureLink Release, SHA-256 0ae2af…74c92), versionCode=134 | `gh release list`, `apksigner verify` no CI run 46185641598 |
| Secrets | KEYSTORE_BASE64/KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD cadastrados; keystore fora do repo; histórico limpo de keystores (filter-repo + clone fresco verificado) | `gh secret list`, clone limpo sem `*.jks/*.p12` |
| Motor | 100% Kotlin no APK (`KotlinUrlAnalyzer`); Rust core com 20 testes locais, não embarcado | `cargo test` (sessões anteriores), estrutura `core/` |
| Marcas | **142** entradas em `assets/brands/br.json` (era 96) — número real lido do arquivo | script python sobre o JSON |
| Interceptação | `LinkInterceptorActivity` (VIEW http/https), transparente; safe→redirect silencioso; suspeito→`VerdictActivity` | manifest + código |
| v0.3.0 | Worker 12h+boot detecta perda de navegador padrão → notificação → re-onboard | `DefaultBrowserCheckWorker`, `BootReceiver` |
| CI | job único `android-release-build` (assembleRelease + apksigner verify + artifact); job `release` em tags `v*` anexa APK | `.github/workflows/ci.yml` (actionlint OK) |

## Matriz existente/testado vs ausente (resumo — detalhe em docs/acceptance-matrix.md)

- **Existente e testado (CI build verde)**: interceptação link, veredito pop-up, redirect p/ navegador alvo, blocklist WorkManager 24h, check default-browser 12h, release assinado.
- **Existente, testado só em build (não em dispositivo)**: tudo acima — o dono testa no celular (v0.2.0 testado manualmente: cacaushowbr.com detectado; botões não abriam — corrigido em v0.2.0 com setPackage).
- **Inseguro/corrigido nesta rodada (v0.4.0)**: `allowBackup=true`→`false`; logs com URL completa→redigidos (`Redact`); sem network security config→adicionado (sem cleartext); sem guard de scheme→só http/https.
- **Ausente até v0.3.2, implementado em v0.4.0**: QR Shield (câmera+galeria+share), redirect shield opt-in, i18n EN+PT-BR, GTR (schema+registry 142 entidades), docs.
- **Pendente (bloqueado/escopo)**: assinatura TUF dos dados, VPN local (VpnService), Compose/Material3 redesign completo com screenshots de emulador, ML local, 20+ idiomas, NFC, análise de APK/PDF, iOS (só matriz de portabilidade).

## Métricas medidas (não inventadas)
- Build CI: ~2 min (run 46185641598: 1m49s–2m23s).
- APK release v0.3.2: **2.466.487 bytes** (debug era ~6,7 MB — minify+shrink reduziu).
- Marcas: 142 (contadas do arquivo). Blocklist embarcada: ver `blocklists/domains.txt` no repo (atualizada por CI/worker).
- Latência/memória do motor: **não medida** neste ambiente (sem dispositivo/emulador) — pendente.
