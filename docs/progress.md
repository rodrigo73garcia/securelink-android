# Progress log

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
