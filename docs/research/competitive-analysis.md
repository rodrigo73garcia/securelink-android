# Competitive analysis (2026-11-28)

Estudados conceitualmente; **nenhum código/design copiado** (licenças/atribuição respeitadas).

| Referência | O que aprendemos p/ o SecureLink | Status no SecureLink |
|---|---|---|
| URLCheck (TrianguloY) | interceptador modular, limpeza de tracking opt-in, navegador de destino | fluxo equivalente implementado (redirect p/ navegador alvo); limpeza de parâmetros pendente |
| RethinkDNS (celzero) | VPN/DNS local sem servidor próprio | VPN local pendente (milestone D) |
| NetGuard (M66B) | ciclo de vida VpnService sem root | referência para milestone D |
| AdAway | gestão de fontes hosts + exceções | blocklist única hoje; múltiplas fontes em `data-sources.yml` (candidatas) |
| InviZible | resiliência de DNS local | referência |
| uBlock Origin | matching eficiente por escopo | bloom filter + índice exato (hoje); FST planejado |
| Quad9 | princípios de DNS antimalware + privacidade | resolver externo é opt-in documentado; nunca obrigatório |
| Netcraft | inteligência de campanhas de phishing | reimplementado com fontes abertas (PhishTank/URLhaus etc. — ver data-sources.yml) |
| Google Safe Browsing | alertas intersticiais claros | **sem API**; veredito local com tela de alerta equivalente |
| VirusTotal | múltiplas fontes agregadas | agregado local de fontes abertas; nenhuma chave/API |
| PhishTank/URLhaus/OpenPhish/MISP | formatos de IOC e Fields | candidatos em data-sources.yml; redistribuição só com licença verificada |
| Now in Android / Compose Samples | arquitetura modular e design system | Serve de referência para o redesign Compose (pendente) |

Posicionamento (ambiência, não fato comparativo): proteção antifraude open source, local, acessível e gratuita.
Não afirmamos "mais completo do mercado" sem benchmark reproduzível (ver docs/implementation-plan.md item de benchmark).
