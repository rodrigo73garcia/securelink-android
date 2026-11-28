# Implementation plan — SecureLink

Ordem de dependências (máximo seguro primeiro). Ver `docs/acceptance-matrix.md` para status atual.

## Feito (v0.3.2 → v0.4.0)
1. Release keystore permanente (Secrets), assembleRelease-only, versionCode dinâmico, apksigner no CI, histórico limpo.
2. Hardening: allowBackup=false, network-security-config, logs redigidos, guard de scheme.
3. QR Shield (câmera via ZXing embedded, galeria/share via ZXing core, classify PIX EMV/CRC16, WiFi, OTP, SMS/TEL/MAILTO, texto; nada abre automático).
4. Redirect shield opt-in com SSRF guard.
5. i18n EN + PT-BR.
6. GTR v1: schema + `registry.br.json` (142 entidades) + `data-sources.yml` + `tools/build_registry.py`.
7. Docs: baseline, threat-model, acceptance-matrix, este plano, ios-portability, competitive-analysis, SECURITY.md, CONTRIBUTING.md.

## Próximos (ordem de prioridade do PROMPT MASTER)
1. **TUF nos dados** (blocklist/GTR): cerimônia de chaves offline do mantenedor; cliente verifica antes de ativar. Gate de release estável.
2. **GTR no engine**: migrar KotlinUrlAnalyzer para ler `registry.br.json` (ou br.json gerado dele) — hoje lê br.json direto.
3. **VPN local/DNS Shield** (VpnService opt-in) — milestone D, com gate de estabilidade separado.
4. **Redirect shield automático p/ encurtadores** (bit.ly etc.) apenas no fluxo controlado, com as proteções já implementadas.
5. **Compose/Material3 redesign** com screenshots reais de emulador + testes de acessibilidade (TalkBack) — precisa de ambiente com SDK/emulador.
6. **Scam Text Engine** (texto colado sem link), OCR local (Tesseract) p/ screenshots, análise de PDF/APK voluntária, NFC.
7. **ML local leve** (ONNX/LiteRT) com model card e benchmark; só entra se superar baseline heurístico.
8. **Idiomas**: expanding beyond EN/PT-BR com revisão por falantes (Weblate ou PRs).
9. **Perfis Essencial/Reforçado/Expert**, TTS local, modo alto contraste/tamanho.
10. **SecureLink Official** (busca local de canais oficiais), Academy, Family, Community Watch (sem backend pago).
11. **CI hardening**: pin de actions por SHA, SBOM (Syft), OSV-Scanner, gitleaks.
12. **F-Droid**: metadados e build reproduzível.

## Limites de ambiente registrados
- Sem Android SDK/NDK/emulador na VM: build Android só via CI (~2 min); testes em dispositivo ficam com o dono.
- AGENTS.md bloqueado pelo sistema (arquivo protegido do agente).
