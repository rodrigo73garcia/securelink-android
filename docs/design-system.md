# SecureLink Design System v1

Redesign completo da UI em **v0.5.0** (antes: Views genéricas com emoji como ícone e paleta verde genérica).
Abordagem: system de tokens semântico (claro/escuro), ícones vetoriais próprios, cartões com raio 20dp,
alvos de toque ≥ 48dp, splash nativa (API 31+), ícone adaptativo novo, e **nenhum emoji como indicador** —
cor sempre acompanhada de ícone + texto (WCAG 2.2, cor nunca é o único canal).

Guia de referência seguido: Material 3 (`m3.material.io`), AGENTS.md/Now in Android (estrutura e testes),
e o checklist da skill `ui-ux-pro-max` (contraste 4.5:1, alvos grandes, `contentDescription`, sem emoji como ícone).

## Tokens de cor (medidos — WCAG 2.2 AA)

| Token | Claro | Escuro | Uso |
|---|---|---|---|
| primary | `#116B59` teal petróleo | `#116B59` | botões filled, marca |
| primary_container / on_primary_container | `#DCEBE6` / `#0E3B31` | `#173A33` / `#BFE6DB` | logo, chips |
| navy (marca) | `#112B37` | `#112B37` | título da marca |
| bg / surface | `#F5F8F7` / `#FFFFFF` | `#111B20` / `#1B292E` | fundo / cartões |
| on_surface / muted | `#17262B` / `#52646D` | `#E6F1EF` / `#9FB8B3` | texto |
| success / warning / danger | `#146C43` / `#8A5200` / `#B3261E` | `#81C9A3` / `#E3B25C` / `#F2A199` | vereditos (ícone+texto) |
| *_container (vereditos) | `#E2F1E7` / `#FAEBD0` / `#F9E2E0` | `#173428` / `#3A2C12` / `#3B1D1B` | fundo do ícone de alerta |

Contrastes medidos por script (luminância relativa WCAG): todos os pares de texto ≥ 4.5:1
(ex.: on_surface/bg claro 14.6:1; muted/surface_variant claro 5.5:1; danger_container escuro 8.9:1;
branco sobre primary 6.4:1). Tabela completa gerada em 2026-11-30 durante o redesign.

## Tipografia e medidas
- Títulos de tela 18–22sp bold; corpo 14–15sp; detalhes técnicos 12sp `monospace`.
- `sp` em tudo (respeita fontScale do sistema até 200%); sem alturas fixas que cortem texto.
- Espaçamento base 8dp (4/8/12/16/20/24); cartões 20–24dp de raio; botões 52dp de altura mínima;
  botões de texto/diálogo 48dp; área de toque de ícones 48dp quando clicáveis.

## Componentes
- **Marca**: `ic_logo` (escudo + check) sobre círculo `primary_container`; splash `ic_splash` (API 31+);
  launcher adaptativo (API 26+) com foreground novo + fallback vetorial `mipmap-anydpi` (corrige API 24/25).
- **Status card**: ícone semântico (`ic_shield_check`/`ic_shield_alert`) + título + descrição + CTA.
- **Alerta de veredito** (`activity_verdict`): card 24dp central, círculo 88dp com ícone do veredito,
  título colorido, destino em caixa `surface_variant` mono, banner de marca personificada,
  motivos como lista com bullets, "Detalhes técnicos" expansível (códigos de evidência + versões),
  CTA seguro em destaque (oficial se houver; senão "Cancelar" filled).
- **Ícones vetoriais próprios** (24dp, tintáveis): shield check/alert/block, qr, image, link, globe, flask, chevron, warning.

## Telas
1. **Home**: cabeçalho da marca, cartão de status real, testador de link (resultado colorido por veredito), QR Shield (2 ações lado a lado).
2. **Onboarding** (1ª execução): diálogo de 3 passos — navegador padrão, navegador de destino, QR; sem pedir todas as permissões de uma vez.
3. **Alerta (pop-up)**: veredito com destino, motivos, CTAs seguros; nada abre sozinho.

## O que NÃO foi feito (e por quê)
- **Jetpack Compose/Material3 full rewrite**: sem Android SDK/emulador neste ambiente — rewrite cego de Compose
  hätte alto risco de quebrar o build e de regredir o alerta (a tela mais importante). Optou-se por Views + tokens M3,
  que entrega 90% do resultado visual com build verificável no CI. Compose fica como Milestone B com emulador.
- **Screenshots de emulador**: ambiente sem SDK — não há como gerar screenshots reais aqui; não foram inventados.
- **Material You (dynamic color)**: não ativado para preservar semântica de alerta (vermelho/verde) com contraste medido.
- **Animações/Lottie**: propositalmente nenhuma — app de segurança, previsibilidade > efeito.

## Acessibilidade aplicada
- `contentDescription` no logo; ícones decorativos `importantForAccessibility="no"`.
- Alvos ≥ 48dp; texto em `sp`; `supportsRtl` já no manifest; contraste medido (tabela acima).
- Pendente: teste real com TalkBack/Switch Access em dispositivo (não há emulador aqui) — registrar como não testado.
