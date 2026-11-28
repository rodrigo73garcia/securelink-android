# Contributing

Obrigado por contribuir! Regras rápidas:

1. **Sem segredos** em commits/PRs (keystores, tokens, `.env`). O CI valida assinatura de release via Secrets.
2. **Gratuito e livre**: nada de dependência paga, API key de usuário, ads ou tracking.
3. Código em inglês; mensagens de UI em recursos (`res/values*`), nunca hardcoded.
4. Commits pequenos e descritivos (`feat:`, `fix:`, `docs:`, `refactor:`).
5. Antes de PR: build verde no CI (push na branch), `cargo test` no core se tocou Rust.
6. Novas marcas em `android/app/src/main/assets/brands/br.json` (domínio oficial real, sem inventar) e rode `python3 tools/build_registry.py`.
7. Issues de segurança/vulnerabilidade: siga `SECURITY.md` (nunca URL maliciosa ativa em público).
8. Issue de falso positivo: descreva o domínio/URL defanged (`exemplo[.]test`), o que esperava e o resultado.
