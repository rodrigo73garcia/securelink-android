# SecureLink — mapa de evolução e estado real

Atualizado após a beta `v0.6.0-beta.2`. “A mãe cuida” significa reduzir decisões, não esconder permissões: Android/iOS exigem consentimento do sistema e nenhum app pode prometer proteção universal. O SecureLink deve sempre mostrar o alcance ativo e continuar útil quando uma permissão for recusada.

## Pedido original → estado

| Meta | Estado real | Próximo gate |
|---|---|---|
| Verificar sem navegador intermediário | Android beta: colar, compartilhar e QR não abrem sozinhos; navegador é opcional | teste em aparelhos com WhatsApp/Telegram/SMS reais, usando mensagens sintéticas |
| Usuário leigo/idoso | fluxo direto, PT-BR/EN, texto maior, resultado orientado | teste moderado de compreensão, fonte ampliada, TalkBack e contraste |
| Unicode invisível/confusables | detector local por codepoint, controles bidirecionais e display explícito | corpus Unicode por idioma e revisão de falsos positivos |
| Alertas automáticos | Android opt-in para quatro mensageiros; sem conteúdo na notificação do SecureLink, sem upload | medir prévias, atraso, duplicação e revogação em aparelhos reais |
| Menor intervenção | configuração guiada, sem pedido automático de acesso de notificações; compartilhamento funciona sem permissão | assistente pós-instalação que só apresenta a próxima ação necessária |
| Banco de sites | 142 fichas, 355 vínculos, 344 hosts; tudo `provisional`; 35 candidatos fora do runtime | evidência independente por host, validade, revogação, revisão humana de finanças |
| Melhor detecção do planeta | objetivo, não alegação. Heurísticas, PSL offline e confusables foram ampliados | benchmark versionado contra corpus licenciado, medir recall/precisão por idioma |
| Malwarebytes/Bitdefender e top 10 | pesquisa documental com 20 fontes e 10 referências em `docs/research/top-10-mobile.md` | transformar práticas em testes de produto, sem copiar alegações de cobertura |
| Android | beta pública assinada `v0.6.0-beta.2`; CI, assinatura e emulador passaram | beta de campo, correções e publicação incremental |
| iOS | arquitetura/parecer; nenhuma implementação | núcleo portátil + Share Extension; testar políticas/capacidades antes de anunciar |
| IA agente 2030 | não implementada e não deve ser autônoma sobre bancos, mensagens ou permissões | primeiro modelo local explicável, modo aconselhamento, dataset com licença e kill switch |
| Proteção ampla de celular | não prometida; antivírus de APK, VPN/DNS, OCR e identidade estão fora desta beta | somente após medir ganho, bateria, privacidade e compatibilidade |

## Princípios de inovação segura

1. **A mãe cuida, mas não sequestra:** bloquear perigos claros, explicar em uma frase e deixar uma saída; nunca tocar em banco, responder mensagens, enviar dados ou conceder permissões sem ação inequívoca.
2. **Automatizar a decisão repetitiva, não a autorização:** análise local automática é padrão; acesso às notificações, VPN, câmera e navegador padrão permanecem escolhas do sistema.
3. **Zero confiança por aparência:** referência de domínio não é allowlist; um site conhecido pode estar comprometido. O resultado deve listar evidências e também o que não foi analisado.
4. **Privacidade verificável:** sem conversa em nuvem, sem telemetria obrigatória e sem logs de conteúdo. Recursos de rede devem ser opt-in, redigidos e falhar para uma decisão local explícita.
5. **Aprender com incidentes sem coletar vítimas:** corpus sintético/licenciado, revisão de campanha, métricas agregadas e remoção de dados pessoais antes de qualquer pesquisa.
6. **Versão honesta:** beta não vira “proteção total” por marketing. Cada release informa capacidade, falha conhecida, hash, assinatura, downgrade e revogação.

## Próximas fatias

- **P0 — Integração desta fatia:** triagem sem link para número novo, pedido de compartilhamento de tela e “conta segura”; teste offline e build Android.
- **P1 — Campo controlado:** roteiro de teste com seis aparelhos, prévias benignas e sintéticas, revogação e TalkBack; não usar conversas pessoais.
- **P1 — Motor de confiança:** schema de evidência por host, expiração, revogação, publisher independente e promoção separada do runtime.
- **P2 — OCR local:** captura escolhida pelo usuário, resultado parcial explícito, sem varrer galeria nem enviar imagem.
- **P2 — iOS:** núcleo compartilhado de Unicode/host e Share Extension, sem prometer interceptação geral.
- **P3 — rede e ML:** somente após benchmark de ganho real e revisão de bateria, políticas e threat model.
