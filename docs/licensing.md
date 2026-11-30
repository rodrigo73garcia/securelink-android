# Licenciamento e estratégia comercial futura

## Situação atual (verificada no código em 2026-11-30)
- O repositório usa **MIT License** (`LICENSE`, Copyright 2024 Rodrigo Garcia) — único arquivo de licença presente.
- O core Rust (`core/`) e o app Android (`android/`) estão sob a mesma MIT neste repositório.

## O que a MIT já permite (relevante para seu plano comercial)
MIT é permissiva: **permite uso comercial, venda, modificar, distribuir fechado e sublicenciar**,
sem pagar royalties. Ou seja: você já pode explorar o SecureLink comercialmente (ex.: serviços,
suporte, hosting pago opcional) **sem trocar a licença do código existente**.

## O que NÃO dá para fazer unilateralmente
- **Ret relicenciar código já publicado sob MIT**: MIT é irrevogável para quem recebeu o código.
  Mudar para "source-available fechado" ou GPL- comercial não apaga a MIT das versões já publicadas.
- **Dual-license futuro** (ex.: GPL/comercial): só é possível se **todos os contribuidores** aceitarem
  (recomenda-se um CLA — Contributor License Agreement — no CONTRIBUTING.md antes de receber PRs externas).
  Sem CLA, um colaborador pode exigir que sua contribuição continue sob MIT.
- Dados/feeds de terceiros (blocklists, GTR) têm licenças próprias — ver `trust-registry/data-sources.yml`;
  não misturar dados com licença restritiva no artefato redistribuído.

## Recomendação prática
1. Manter **MIT** no código (já permite monetização via serviços, sem fechar o código).
2. Se quiser um tier pago no futuro, vender **serviço** (suporte, infraestrutura, SSO corporativo), não o código.
3. Adicionar **CLA** no CONTRIBUTING.md agora, antes de PRs externas, para preservar a opção de dual-license depois.
4. Para distribuição futura em lojas (Google Play pago, Apple Developer pago): custo operacional seu,
   não do usuário do app — manter app 100% gratuito continua válido.
5.Futuro iOS/extensão de navegador: mesma licença MIT pode ser mantida; extensão de navegador **não foi
   implementada nesta rodada** (proibido pela especificação atual) — está no roadmap como item futuro,
   sem mudança de licença envolvida.

## Verificação jurídica
Trocar ou complementar licenças envolve análise jurídica — este documento é orientação técnica,
não parecer jurídico. Antes de qualquer mudança de licença, consulte um advogado e obtenha
consentimento dos contribuidores (CLA).
