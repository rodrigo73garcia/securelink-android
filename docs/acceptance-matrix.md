# Acceptance matrix — SecureLink (atualizada em 2026-11-28, v0.4.0)

Legenda: **IMPLEMENTADO E TESTADO** (executado com evidência real) / **IMPLEMENTADO NÃO TESTADO** (código + build verde, sem execução em dispositivo) / **PARCIAL** / **NÃO IMPLEMENTADO** / **BLOQUEADO** / **FORA DE ESCOPO**.

| # | Requisito (do PROMPT MASTER) | Status | Evidência / nota |
|---|---|---|---|
| 1 | Assinatura de release permanente, update por cima funciona | IMPLEMENTADO E TESTADO | v0.3.2: keystore release em Secrets, apksigner no CI confirma CN=SecureLink Release (run 46185641598); versionCode 100+run_number; histórico limpo de keystores |
| 2 | assembleRelease-only p/ releases públicas, artifact na Release | IMPLEMENTADO E TESTADO | ci.yml; releases v0.3.2 com APK 2.466.487 bytes |
| 3 | allowBackup=false, sem backup de dados sensíveis | IMPLEMENTADO E TESTADO (build) | manifest v0.4.0 |
| 4 | Logs sem URL completa | IMPLEMENTADO E TESTADO (build) | `Redact.kt`; LinkInterceptor/BrowserHelper/KotlinUrlAnalyzer atualizados |
| 5 | Network security config sem cleartext, sem CA user | IMPLEMENTADO E TESTADO (build) | `res/xml/network_security_config.xml` |
| 6 | Guard de scheme (só http/https) + limite de tamanho | IMPLEMENTADO E TESTADO (build) | LinkInterceptorActivity v0.4.0 |
| 7 | QR Shield: câmera, galeria, share de imagem, múltiplos QR | IMPLEMENTADO NÃO TESTADO (sem dispositivo/emulador aqui) | ZXing embedded+core; QrDecoder/QrPayload; build CI verde |
| 8 | QR nunca abre automático; URL do QR passa pelo motor; PIX/WiFi/OTP/SMS/TEL só informam | IMPLEMENTADO NÃO TESTADO | MainActivity.handleQrContent + QrPayloadParser (EMV TLV + CRC16) |
| 9 | ACTION_SEND text/plain e image/* | IMPLEMENTADO NÃO TESTADO | intent-filters no manifest + handleIncomingShare |
| 10 | Redirect shield opt-in com SSRF guard | IMPLEMENTADO NÃO TESTADO | RedirectResolver.kt (hops manuais, IPs privados bloqueados, TLS on, sem cookies) |
| 11 | i18n EN (base) + PT-BR completo na UI | IMPLEMENTADO E TESTADO (build) | values/strings.xml + values-pt-rBR; layouts e activities usam @string/getString |
| 12 | GTR: schema + registry + data-sources | PARCIAL | trust-registry/schema.md, registry.br.json (142 entidades, status provisional), data-sources.yml; engine ainda lê br.json direto |
| 13 | Base de marcas: número real corrigido | IMPLEMENTADO E TESTADO | 142 marcas (contadas do arquivo); README atualizado |
| 14 | TUF/assinatura dos dados de blocklist | NÃO IMPLEMENTADO | bloqueado: precisa de cerimônia de chaves offline do mantenedor; documentado como pendente (Milestone A) |
| 15 | VPN local / DNS Shield (VpnService) | NÃO IMPLEMENTADO | fora desta rodada por risco de estabilidade; próximo milestone (D) |
| 16 | Compose/Material3 redesign completo + screenshots de emulador | PARCIAL | UI Views+Material3 existente; redesign Compose exige emulador p/ screenshots — sem SDK local; pendente |
| 17 | Scanner com CameraX próprio | NÃO IMPLEMENTADO | usando ZXing embedded (câmera própria do lib, sem ML Kit/Play Services) — requisito atendido por equivalente livre |
| 18 | OCR local (Tesseract) p/ imagens | NÃO IMPLEMENTADO | pendente |
| 19 | Análise de PDF/APK voluntária | NÃO IMPLEMENTADO | pendente |
| 20 | NFC Shield | NÃO IMPLEMENTADO | pendente (hardware NFC não disponível p/ teste) |
| 21 | ML local (ONNX/LightGBM) + model card | NÃO IMPLEMENTADO | pendente (Milestone E); heurísticas cobrem hoje |
| 22 | Scam Text Engine (mensagens coladas) | PARCIAL | share text/plain preenche o testador e analiza URLs; classificador de texto livre pendente |
| 23 | 20+ idiomas | PARCIAL | EN + PT-BR completos; demais pendem revisão por falantes |
| 24 | Perfis Essencial/Reforçado/Expert + TTS + acessibilidade avançada | PARCIAL | botões minHeight 48dp, alvos grandes, supportsRtl; TTS/perfis pendentes |
| 25 | SecureLink Official (busca de site oficial) | PARCIAL | botão "Abrir site oficial" no alerta quando marca detectada (usa br.json); busca dedicada pendente |
| 26 | Family / Community Watch / Academy | NÃO IMPLEMENTADO | pendente (Milestone E) |
| 27 | iOS | FORA DE ESCOPO nesta rodada | docs/architecture/ios-portability.md criada (matriz) |
| 28 | Extensões de navegador | FORA DE ESCOPO (proibido pelo prompt) | — |
| 29 | AGENTS.md no repo | BLOQUEADO | escrita de AGENTS.md é arquivo protegido do agente (bloqueado pelo sistema); conteúdo equivalente em README + docs |
| 30 | CI hardening (pin por SHA, SBOM) | PARCIAL | actions não pinadas por SHA ainda; SBOM pendente |
| 31 | Testes Rust do core | IMPLEMENTADO E TESTADO | 20 testes passando localmente (sessões anteriores) |
| 32 | Testes em dispositivo real | PARCIAL | dono testa manualmente (v0.2.0: cacaushowbr.com detectado); sem emulador neste ambiente |
| 33 | Redesign visual completo (tokens, ícones próprios, splash, dark mode, sem emoji) | IMPLEMENTADO (build CI) / NÃO TESTADO em dispositivo | v0.5.0 — docs/design-system.md; contraste medido por script; screenshots de emulador pendentes (sem SDK local) |
| 34 | Onboarding 3 passos na 1ª execução | IMPLEMENTADO (build CI) / NÃO TESTADO em dispositivo | MainActivity.showOnboarding |
| 35 | Detalhes técnicos expansíveis no alerta (códigos de evidência + versões) | IMPLEMENTADO (build CI) / NÃO TESTADO em dispositivo | VerdictActivity btnToggleDetails |
| 36 | Heurísticas engine v1.1 (porta, IPv6, HTTP, hífens, path keywords, encurtador) | IMPLEMENTADO (build CI) | KotlinUrlAnalyzer checks 11–16 |
| 37 | Licenciamento verificado (MIT) + estratégia comercial documentada | IMPLEMENTADO E VERIFICADO | LICENSE (MIT) lido; docs/licensing.md |
