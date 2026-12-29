## 2026-12-29 — pós-beta 0.6.0 (fatias locais em revisão)
- Auditoria confirmou que a beta atende verificação compartilhada/manual sem navegador obrigatório e alertas Android opt-in; iOS, OCR, VPN/DNS, ML local e antivírus de APK permanecem fora de implementação.
- Motor de host passou a usar PSL offline via Guava, confusables com menor falso positivo e referência sem allowlist. Catálogo: 142 fichas, 355 vínculos, 344 hosts; provisórios, não garantia de segurança.
- Triagem local foi ampliada para número novo, solicitação de tela e “conta segura”. Revisão fail-closed encontrou e corrigiu sintaxe do listener e restaura encaminhamento automático somente para vereditos SAFE; suspeitos continuam com decisão explícita.
- Próximo gate: build Android, testes unitários/emulador e revisão da diff antes de publicar nova versão.

# Progress log

## 2026-12-01 — Próxima fatia: seletor de navegador em debug

- **Escopo:** confirmar que a lista do seletor continua visível com apenas um navegador instalado. Usar sessão nova `hermes -p nvidia-dev chat`, sem fallback GPT Plus.
- **Aceite:** `python3 -B -m unittest discover -s tests -v` verde; `cd android && ./gradlew testDebugUnitTest assembleDebug --no-daemon` verde; em emulador, com um navegador elegível, confirmar que a opção aparece e pode ser selecionada. Registrar resultados do build e do emulador separadamente.
- **Evidência atual:** suíte Python de contrato de fonte 5/5 em cópia limpa do HEAD. O Gradle configurou o projeto, mas `testDebugUnitTest assembleDebug` parou por falta da plataforma Android 34, inclusive ao apontar para `/usr/lib/android-sdk`; `adb devices -l` não listou dispositivo. Build Kotlin e interação com um único navegador continuam não verificados.
- **Fora do escopo:** assinatura, keystore, workflow de release e publicação.

## 2026-11-30 — v0.5.0 (redesign visual + engine v1.1) — build em CI
- **Redesign completo da UI (Design Tokens v1, docs/design-system.md)**: paleta teal petróleo/navy medida em WCAG AA (todos os pares ≥ 4.5:1), tema claro/escuro com `values-night/colors.xml`, splash nativa API 31+, ícone adaptativo novo + fallback vetorial `mipmap-anydpi` (corrige API 24/25), ícones vetoriais próprios (escudo check/alert/block, QR, link, globo...), sem emoji como indicador, cartões 20–24dp, botões ≥ 48–52dp.
- **Alerta de veredito premium**: card central 24dp, círculo semântico 88dp com ícone do veredito, destino em caixa mono, banner de marca personificada, "Detalhes técnicos" expansível (códigos de evidência + versão do motor/app), CTA seguro em destaque (oficial ou Cancelar filled).
- **Onboarding** de 3 passos na 1ª execução (não empilha com diálogo de reativação).
- **Motor v1.1**: +6 heurísticas — porta não padrão (+15), IPv6 literal (+45), HTTP sem criptografia (+15), ≥3 hífens no SLD (+10), keywords de golpe no path em host não oficial (+20), encurtador conhecido (+10).
- **Licenciamento**: LICENSE verificado = MIT (já permite uso comercial); docs/licensing.md criado com estratégia (manter MIT, vender serviço, CLA antes de PRs externas, nota sobre futuro iOS/extensão — fora de escopo nesta rodada).
- Pendente inalterado: TUF, VPN local, Compose+emulador, ML local, +idiomas, NFC, PDF/APK, AGENTS.md (bloqueado), screenshots reais de emulador (sem SDK neste ambiente).

## 2026-11-28 — v0.4.0 PUBLICADO (tag v0.4.0, run 46203307381 success)
- APK: `securelink-v0.4.0.apk`, 2.649.431 bytes, versionCode=140, versionName=0.4.0
- Assinatura verificada no CI: `CN=SecureLink Release`, SHA-256 `0ae2afa16cfb1cebf54dbb6e142c37841d30d40002100771ccc1a4eca7274c92` (mesma chave de todas as releases → update por cima funciona)
- SHA-256 do APK: `ea0a6164b074f19bd78526dc92b34f446c19015566856c003f3eb843d413e83b`
- Link: https://github.com/rodrigo73garcia/securelink-android/releases/download/v0.4.0/securelink-v0.4.0.apk
- Novidades: QR Shield (câmera ZXing embedded + galeria/share ZXing core; classifica URL/Wi-Fi/PIX EMV+CRC16/OTP/SMS/TEL/MAILTO/texto; nada abre automático), redirect shield opt-in (SSRF guard), i18n EN+PT-BR, hardening (allowBackup=false, network-security-config, logs redigidos, guard de scheme), marcas 96→142, GTR v1, docs completa.
- Pendente: TUF nos dados, VPN local, Compose redesign c/ screenshots de emulador, ML local, +idiomas, NFC, análise PDF/APK, AGENTS.md (bloqueado pelo sistema — arquivo protegido).

## 2026-11-28 — v0.3.2 PUBLICADO (run 46185641598)
- Release keystore permanente via GitHub Secrets; assembleRelease-only; versionCode=100+run_number; histórico limpo de keystores (filter-repo).

## 2026-11-26 — v0.3.0
- DefaultBrowserCheckWorker 12h+boot → notificação → re-onboard (escolha de navegador interno + reativar 1 toque).

## 2026-11-25 — v0.2.0
- Intermediário invisível: safe→redirect silencioso; suspeito→pop-up (abrir oficial/abrir mesmo assim/cancelar via setPackage). Testado pelo dono: cacaushowbr.com detectado.