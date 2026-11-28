# Progress log

## 2026-11-28 — v0.4.0 (em build CI no momento do commit)
- Hardening: allowBackup=false, network_security_config, logs redigidos (Redact), guard de scheme http/https, limite 4096 chars.
- QR Shield: scan por câmera (ZXing embedded), QR de imagem (galeria/share), classificação de payload (URL/WiFi/PIX EMV+CRC16/OTP/SMS/TEL/MAILTO/texto); nada abre automático; URL de QR passa pelo motor e abre VerdictActivity se suspeito.
- Redirect shield opt-in no testador (hops manuais, SSRF guard, TLS intacto, sem cookies, máx 8 hops).
- i18n: EN base + PT-BR completos (layouts, diálogos, notificações de UI).
- Marcas: 96 → **142** (bancos, utilidades, telecom, gov, cripto, global). GTR v1 gerado (trust-registry/registry.br.json).
- Docs: baseline, threat-model, acceptance-matrix, implementation-plan, ios-portability, competitive-analysis, SECURITY.md, CONTRIBUTING.md.
- Pendente: TUF nos dados, VPN local, Compose redesign c/ screenshots, ML local, +idiomas, NFC, PDF/APK, AGENTS.md (bloqueado pelo sistema).

## 2026-11-26 — v0.3.0
- DefaultBrowserCheckWorker 12h+boot → notificação → re-onboard (escolha de navegador interno + reativar 1 toque). Release assinada? não (debug) — corrigido em v0.3.2.

## 2026-11-25 — v0.2.0
- Intermediário invisível: safe→redirect silencioso; suspeito→pop-up com abrir oficial/abrir mesmo assim/cancelar via setPackage. Testado pelo dono: cacaushowbr.com detectado.

## 2026-11-24/25 — v0.1.0/v0.3.1/v0.3.2 (infra)
- CI Kotlin puro; v0.3.1 keystore dev fixa (depois removida do histórico); v0.3.2 release keystore permanente via Secrets + versionCode dinâmico + assembleRelease + release em tags.
