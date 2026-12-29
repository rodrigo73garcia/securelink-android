# Global Trust Registry (GTR) — schema v1

Base independente e auditável que relaciona **entidades** (marcas/instituições) a
**domínios oficiais** com estado de verificação. Uma entrada oficial é *contexto de
identidade*, **não** prova de segurança de um link (site oficial pode ser invadido,
subdomínio abandonado etc.).

## Estados de verificação

| Estado | Significado |
|---|---|
| `verified` | 2+ fontes primárias/independentes confirmam a associação entidade↔domínio |
| `corroborated` | 1 fonte forte + 1 secundária |
| `provisional` | curado pelo mantenedor, sem verificação independente ainda |
| `unknown` | sem evidência |
| `quarantined` | suspeita de comprometimento; não usar como "oficial" |
| `revoked` | removido (domínio expirado/re-registrado etc.) |

## Estrutura (registry.br.json)

```json
{
  "schema_version": 1,
  "registry": "securelink-gtr",
  "region": "BR+global-curated",
  "generated_at": "2026-11-28",
  "source_file": "android/app/src/main/assets/brands/br.json",
  "source_sha256": "...",
  "entity_count": 142,
  "entities": [
    {
      "schema_version": 1,
      "entity_id": "br-<hash12>",
      "legal_name": "Nome",
      "brand_names": [{"name": "...", "language": "pt", "script": "Latn"}],
      "identifiers": [],
      "category": "banking",
      "countries": ["BR"],
      "domains": [
        {"domain": "exemplo.com.br", "scope": "exact_or_explicit_subdomains",
         "purpose": "corporate", "status": "provisional",
         "evidence_ids": ["brands/br.json"], "verified_at": null, "expires_at": null}
      ],
      "android_apps": [],
      "ios_apps": [],
      "verification_status": "provisional",
      "risk_priority": "high",
      "last_verified_at": null
    }
  ]
}
```

## Regras de governança

- Nunca inventar domínio a partir de ticker/nome.
- `provisional`/`unknown` **não é fraude** — só não apresentar como "oficial verificado".
- Mudanças em domínios de bancos/login/pagamento exigem revisão humana (ver Trust Pipeline).
- Geração: `python3 tools/build_registry.py` (a partir de `assets/brands/br.json`).
- O app usa hoje `br.json` diretamente no motor; a migração do engine para consumir o GTR
  está registrada em `docs/implementation-plan.md`.

## Área de candidatos (fora do schema de runtime)

`candidates.json` e `candidate-sources.json` são entradas revisadas no repositório para
`python3 tools/validate_candidates.py`. O relatório usa `artifact_type: candidate_review_only`,
não é `registry.br.json` e não contém entidades, permissões ou instruções para o app. Ver
[arquitetura, comandos e política de promoção](../docs/architecture/global-trust-registry.md).
