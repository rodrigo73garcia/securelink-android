# SECURITY.md

## Reportar vulnerabilidades

- Use **GitHub Private Vulnerability Reporting** neste repositório (Security → Advisories → "Report a vulnerability"), se habilitado.
- Alternativa: abra uma issue **sem** URLs maliciosas ativas, credenciais ou dados de vítimas — use formato defanged (`hxxps://exemplo[.]test`).
- Nunca publique em issue pública: link de phishing ativo, token, senha, dado pessoal de terceiro.

## Processo
- Confirmação em até 5 dias úteis; avaliação de severidade (CVSS quando aplicável); correção em release com `versionCode` maior; crédito ao reportante se desejar.
- Versões suportadas: última release publicada (tags `v*`).

## Escopo do app
- O SecureLink **não** instala CA, não descriptografa HTTPS, não usa AccessibilityService para ler outros apps, não faz root, não lê SMS/notificações continuamente.
- Permissões usadas: INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, POST_NOTIFICATIONS, CAMERA (só no scanner QR, em runtime).
- Dados locais: preferências (navegador alvo, estatísticas agregadas) — `allowBackup=false`.
- Atualizações de blocklist: download de `blocklists/domains.txt` deste repositório (HTTPS, sem cleartext). **Pendente**: assinatura TUF dos dados (ver `docs/acceptance-matrix.md`).

## Chaves
- Release keystore fica **fora** do repo (GitHub Secrets + arquivo local do mantenedor). O histórico foi limpo de keystores de dev (filter-repo, 2026-11-28).
- Nunca assine release com chave debug.
