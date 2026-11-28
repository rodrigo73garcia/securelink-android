#!/usr/bin/env python3
"""
Gera trust-registry/registry.br.json a partir de android/app/src/main/assets/brands/br.json.

Cada marca do br.json vira uma entidade do Global Trust Registry (GTR) com:
- entity_id derivado do official_domain
- legal/brand name, categoria, país
- domains com status "provisional" (curado à mão pelo mantenedor; ainda não verificado
  por 2 fontes independentes — ver docs/security/threat-model.md)
- evidence apontando para o arquivo de origem + hash

Uso: python3 tools/build_registry.py
"""
import hashlib
import json
import datetime
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "android/app/src/main/assets/brands/br.json")
DST = os.path.join(ROOT, "trust-registry/registry.br.json")

CATEGORY_HINTS = {
    "banco": "banking", "bank": "banking", "caixa": "banking", "santander": "banking",
    "itau": "banking", "bradesco": "banking", "nubank": "banking", "inter": "banking",
    "c6": "banking", "pagseguro": "payments", "pagbank": "payments", "paypal": "payments",
    "picpay": "payments", "mercado pago": "payments", "stripe": "payments", "stone": "payments",
    "cielo": "payments", "getnet": "payments", "pix": "payments", "bcb": "government",
    "correios": "postal", "gov": "government", "receita": "government", "inss": "government",
    "tse": "government", "detran": "government", "anatel": "regulator", "aneel": "regulator",
    "sabesp": "utility", "cemig": "utility", "enel": "utility", "neoenergia": "utility",
    "cpfl": "utility", "vivo": "telecom", "claro": "telecom", "tim": "telecom", "oi": "telecom",
    "sky": "telecom", "net": "telecom", "petrobras": "energy", "vale": "energy",
    "amazon": "marketplace", "mercado livre": "marketplace", "shopee": "marketplace",
    "aliexpress": "marketplace", "shein": "marketplace", "magazine luiza": "retail",
    "casas bahia": "retail", "ponto": "retail", "americanas": "retail", "olx": "marketplace",
    "enjoei": "marketplace", "ifood": "food_delivery", "rappi": "food_delivery",
    "uber": "transport", "99": "transport", "localiza": "transport", "movida": "transport",
    "azul": "airline", "gol": "airline", "latam": "airline", "decolar": "travel",
    "booking": "travel", "airbnb": "travel",
    "google": "tech", "microsoft": "tech", "apple": "tech", "meta": "social",
    "facebook": "social", "instagram": "social", "whatsapp": "social", "telegram": "social",
    "tiktok": "social", "twitter": "social", "x": "social", "linkedin": "social",
    "youtube": "social", "snapchat": "social", "pinterest": "social", "reddit": "social",
    "twitch": "social", "discord": "social", "netflix": "streaming", "spotify": "streaming",
    "disney": "streaming", "hbo": "streaming", "globoplay": "streaming", "steam": "gaming",
    "epic": "gaming", "playstation": "gaming", "xbox": "gaming", "riot": "gaming",
    "nintendo": "gaming", "blizzard": "gaming", "coursera": "education", "udemy": "education",
    "alura": "education", "dio": "education", "khan": "education", "usp": "education",
    "aws": "cloud", "azure": "cloud", "cloudflare": "cloud", "digitalocean": "cloud",
    "netlify": "cloud", "vercel": "cloud", "github": "dev", "gitlab": "dev",
    "bitbucket": "dev", "docker": "dev", "stackoverflow": "dev",
    "chase": "banking", "wells": "banking", "citi": "banking", "coinbase": "crypto",
    "binance": "crypto", "kraken": "crypto", "revolut": "banking", "n26": "banking",
    "robinhood": "investments", "xp": "investments", "btg": "investments", "rico": "investments",
    "easynvest": "investments",
}

def guess_category(name: str) -> str:
    n = name.lower()
    for hint, cat in CATEGORY_HINTS.items():
        if hint in n:
            return cat
    return "other"

def main():
    brands = json.load(open(SRC, encoding="utf-8"))
    src_bytes = open(SRC, "rb").read()
    src_hash = hashlib.sha256(src_bytes).hexdigest()
    today = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d")

    entities = []
    for b in brands:
        dom = b["official_domain"].lower()
        entity_id = "br-" + hashlib.sha256(dom.encode()).hexdigest()[:12]
        entities.append({
            "schema_version": 1,
            "entity_id": entity_id,
            "legal_name": b["name"],
            "brand_names": [{"name": b["name"], "language": "pt", "script": "Latn"}],
            "identifiers": [],
            "category": guess_category(b["name"]),
            "countries": ["BR"] if dom.endswith(".br") else ["global"],
            "domains": [
                {
                    "domain": dom,
                    "scope": "exact_or_explicit_subdomains",
                    "purpose": "corporate",
                    "status": "provisional",
                    "evidence_ids": ["brands/br.json"],
                    "verified_at": None,
                    "expires_at": None,
                }
            ] + [
                {
                    "domain": a.lower(),
                    "scope": "exact_or_explicit_subdomains",
                    "purpose": "corporate",
                    "status": "provisional",
                    "evidence_ids": ["brands/br.json"],
                    "verified_at": None,
                    "expires_at": None,
                }
                for a in b.get("alt_domains", [])
            ],
            "android_apps": [],
            "ios_apps": [],
            "verification_status": "provisional",
            "risk_priority": "high" if b.get("priority", 0) >= 90 else "medium",
            "last_verified_at": None,
        })

    registry = {
        "schema_version": 1,
        "registry": "securelink-gtr",
        "region": "BR+global-curated",
        "generated_at": today,
        "source_file": "android/app/src/main/assets/brands/br.json",
        "source_sha256": src_hash,
        "entity_count": len(entities),
        "verification_note": "Domínios curados pelo mantenedor (provisional). Verificação independente em 2+ fontes ainda pendente — ver docs/security/threat-model.md.",
        "entities": entities,
    }

    os.makedirs(os.path.dirname(DST), exist_ok=True)
    json.dump(registry, open(DST, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    print(f"OK: {DST} com {len(entities)} entidades (fonte sha256={src_hash[:16]}...)")

if __name__ == "__main__":
    main()
