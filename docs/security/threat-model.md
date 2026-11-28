# Threat model — SecureLink Android (v0.4.0)

## Ativos
1. O usuário (vítima de phishing) e seus dados/credenciais/bancos.
2. Integridade do fluxo "clicou no link → aberto no navegador certo, com o destino certo".
3. Dados locais do app (navegador alvo, estatísticas) — `allowBackup=false`.
4. Assinatura do APK (release key) e dos dados de blocklist (hoje HTTPS-only; TUF pendente).
5. Segredos do mantenedor (GitHub token, keystore) — fora do repo, em Secrets.

## Adversários
- Golpistas (phishing, homógrafos, typosquatting, QR falsos, PIX adulterado).
- Apps maliciosos no próprio dispositivo (intent injection, content:// malicioso, deep links).
- Rede (MITM — mitigado por TLS padrão + sem cleartext + sem CA própria; DNS poisoning — fora de escopo sem VPN).
- Comprometimento da cadeia de atualização (blocklist envenenada, APK trocado).

## Fluxos e limites de confiança
| Fluxo | Limite |
|---|---|
| Link clicado → LinkInterceptorActivity | Confia no que o Android entrega no intent; valida scheme (só http/https) e tamanho (≤4096) |
| Análise local (KotlinUrlAnalyzer) | 100% local; blocklist local + marcas; absence of signal ≠ safe |
| Abertura no navegador alvo | `setPackage(navegador salvo)`; nunca abre no próprio SecureLink (anti-loop) |
| QR (câmera/galeria/share) | decode offline (ZXing); nada abre automático; URL passa pelo motor; PIX/WiFi/OTP só mostra informação + aviso |
| Redirect shield (opt-in) | segue hops manualmente com SSRF guard (IPs privados bloqueados), TLS intacto, sem cookies; limite 8 hops |
| Blocklist update (WorkManager 24h) | baixa `blocklists/domains.txt` via HTTPS; **sem assinatura ainda (TUF pendente)**; falha → mantém última base |
| Notificação de perda de default browser | canal alto, POST_NOTIFICATIONS runtime; sem dados de navegación na notificação |

## Riscos residuais conhecidos
- Links abertos dentro de WebViews de outros apps, digitados direto no navegador, ou App Links verificados **não passam** pelo SecureLink (limitação da plataforma Android — documentado no README).
- Redirect shield tem rebinding DNS residual (validamos todos os IPs antes de conectar, mas a conexão re-resolve; mitigação parcial documentada).
- Blocklist sem assinatura criptográfica até TUF ser implementado (risco: MITM bloqueado por TLS; risco de fonte comprometida no repo — mitigado por revisão de PR).
- Play Protect pode bloquear sideload no primeiro install (fora do controle do app; instruções no release).

## Abuso de permissões (inventário)
INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, POST_NOTIFICATIONS, CAMERA (runtime, só no scanner). Sem QUERY_ALL_PACKAGES (só `<queries>` de VIEW http/https). Sem AccessibilityService, sem SMS, sem contatos, sem localização.

## Dados tratados como não confiáveis
Conteúdo de páginas, QR, imagens, PDFs, shares, blocklists baixadas, notificações — nunca executados como instrução; QR/PDF/APK nunca executam payload; logs redigidos (`Redact`).
