# Segurança móvel: dez referências para o SecureLink

**Pesquisa documental · 29/12/2026 · Android e iOS**

A referência mais próxima do fluxo de abertura de links é o **Sophos Link Checker**: ele assume o papel de navegador padrão e explica por que não vê links abertos dentro de outros apps.[15] O **AVG Link Guard** ilustra onde intervir: antes de encaminhar o link externo ao navegador.[2] Para o SecureLink, a prioridade é mostrar ao usuário **qual endereço foi analisado, por que houve um alerta e quando a verificação não ocorreu**.

## Como a amostra foi escolhida

Seleção intencional, em ordem alfabética, **sem classificação de qualidade**. Critérios de inclusão: documentação pública do fornecedor, ao menos um fluxo relevante para prevenção de golpes ou instalação segura e uma decisão de produto que o SecureLink possa avaliar. A amostra reúne seis suítes de consumo (Avast, AVG, Bitdefender, ESET, Kaspersky e Malwarebytes), um exemplo de denúncia (Norton), dois casos com documentação de uso gerenciado (Microsoft e Sophos) e uma proteção nativa como referência de instalação (Google). O Play Protect não é um app independente de análise de links.[8]

As colunas de plataforma descrevem o que os fornecedores documentam, não resultados de testes próprios. Quando a fonte cobre apenas uma edição, um plano ou um sistema, a tabela não presume equivalência. A última coluna contém propostas para o projeto, não alegações sobre os concorrentes.

## Comparação por fluxo

| Produto | Android | iOS | Prática transferível e limite |
| --- | --- | --- | --- |
| **Avast One** | A Proteção Avançada do Android pode impedir a ativação do Web Guard.[1] | A FAQ confirma a ativação do Avast One no iOS em uma oferta específica, sem estabelecer paridade do Web Guard.[1] | Explicar quando uma configuração do sistema impede a proteção. Oferecer verificação manual sem pedir que o usuário enfraqueça o aparelho. |
| **AVG AntiVirus / Mobile Security** | O Link Guard avisa sobre links de e-mails e mensagens antes de abri-los no navegador.[2] | O Web Guard requer VPN local; o SMS Guard verifica mensagens.[3] | Distinguir a inspeção de um link recebido do monitoramento da navegação. Não chamar o primeiro de proteção contínua. |
| **Bitdefender Mobile Security** | A proteção paga contra golpes detecta links em SMS, mensageiros e notificações.[4] | A função paga filtra mensagens e examina eventos de calendário.[5] | Identificar o canal de entrada quando conhecido. Analisar um link compartilhado não exige prometer leitura da conversa. |
| **ESET Mobile Security** | A documentação distingue suporte completo, com subpáginas, de suporte limitado ao domínio.[6] | O Link Checker compara URLs com a base da ESET.[7] | Dizer se o resultado vale para o domínio ou para o endereço completo. Não estender a confiança de um domínio a todo conteúdo hospedado nele. |
| **Google Play Protect** | Verifica apps na instalação e periodicamente; pode pedir envio de apps desconhecidos para análise.[8] | Fora do escopo da documentação Android consultada.[8] | Separar o risco do endereço de download da segurança do APK. Um parecer sobre o link não valida o arquivo. |
| **Kaspersky** | O Safe Browsing consulta a nuvem Kaspersky Security Network antes da abertura.[9] | O Phishing & Malware Filter verifica automaticamente links abertos no aparelho.[10] | Mostrar se houve consulta externa. Se uma fonte estiver indisponível, não apresentar a ausência de resposta como sinal favorável. |
| **Malwarebytes Mobile Security** | Inclui proteção web, Scam Guard e verificação e remoção de ameaças.[11] | Lista proteção web, Scam Guard, proteção de chamadas e bloqueio de anúncios e rastreadores.[11] | Organizar a ajuda por tarefa: “Recebi um link” e “Já abri o link”. Não confundir orientação com remoção de malware. |
| **Microsoft Defender for Endpoint** | O administrador pode configurar a proteção web pelo Intune.[12] | A proteção web usa uma VPN local que não envia o tráfego para fora do dispositivo.[13] | Descrever o caminho dos dados e quem controla cada opção. Política corporativa não é requisito para um verificador pessoal. |
| **Norton 360** | Em planos elegíveis, o Safe Call permite enviar detalhes de chamadas suspeitas para avaliação.[14] | O mesmo guia inclui iOS e delimita os planos com acesso.[14] | Adaptar a denúncia voluntária a links: mostrar uma prévia dos dados e permitir cancelar. Uma denúncia não confirma fraude. |
| **Sophos Intercept X for Mobile** | O Link Checker deixa de atuar se outro navegador se torna padrão e não vê links abertos internamente.[15] | A política gerenciada do Sophos Mobile Threat Defense cobre navegadores e conexões de apps; não é evidência de paridade com o app pessoal.[16] | Verificar o papel de navegador padrão ao voltar das configurações e oferecer “Compartilhar” ou “Colar” quando o fluxo automático não se aplicar. |

## O que os testes independentes mediram

Em maio de 2026, a AV-Comparatives testou **3.156 APKs maliciosos** e **500 apps legítimos** em aparelhos reais com Android 16 e internet ativa.[17] A tabela reproduz apenas os participantes da amostra com resultados nessa rodada. Um falso positivo é um app legítimo sinalizado indevidamente.

| Participante | Proteção contra APKs maliciosos | Falsos positivos em 500 apps legítimos |
| --- | ---: | ---: |
| Avast, AVG e Norton (cada produto) | 99,6% | 2 [17] |
| Bitdefender | 100% | 2 [17] |
| Google | 98,9% | 8 [17] |
| Kaspersky | 99,9% | 1 [17] |

Avast, AVG e Norton pertencem à Gen Digital e usam o motor Avast; os resultados não representam três motores independentes.[17] **Os percentuais não medem detecção de phishing por URL, mensagens, QR codes ou proteção no iOS.** Não são estimativas de desempenho do SecureLink.

Outros recortes, mantidos separados para não misturar métricas ou anos:

- **Sophos:** em maio de 2026, o AV-TEST atribuiu ao Intercept X for Mobile 9.7 no Android 6 de 6 pontos em cada categoria: proteção, desempenho e usabilidade.[18]
- **ESET:** em maio de 2025, a AV-Comparatives registrou 99,6% de proteção e nenhum falso positivo em outra amostra, com 3.322 APKs maliciosos. O laboratório registrou uma falha que aumentou as perdas de detecção; o fornecedor informou que a corrigiu depois.[19]
- **Malwarebytes:** o AV-TEST atribuiu 5 de 6 pontos em proteção ao Security 3.7 para Android em julho de 2020.[20] É um registro histórico, não uma avaliação do Scam Guard atual.
- **Microsoft Defender for Endpoint:** não há resultado para essa edição nas duas rodadas de maio de 2026 consultadas.[17][18] Ausência na amostra não equivale a reprovação.

## Lacunas e decisões para o SecureLink

O [guia do projeto](../../README.pt-BR.md) descreve análise local de links, compartilhamento, colagem e leitura de QR. As propostas abaixo são critérios para validar esses fluxos, não defeitos confirmados nem funcionalidades já entregues.

| Pergunta em aberto | Como verificar | Critério de aceitação proposto |
| --- | --- | --- |
| O usuário sabe quando não houve análise? | Alternar o navegador padrão; comparar abertura externa, navegador interno, compartilhamento e colagem. | A tela de estado reflete a configuração atual, explica a limitação dos navegadores internos e oferece um caminho manual. |
| O alerta explica o risco sem dar falsa garantia? | Apresentar endereços sintéticos com domínio parecido, encurtador e destino desconhecido, por texto e QR. | O alerta destaca o domínio, descreve o sinal em português e permite voltar sem abrir. Se o destino final não foi consultado, isso fica explícito. |
| A verificação local preserva dados sensíveis? | Usar URLs de teste com marcadores fictícios na consulta e no fragmento; conferir tráfego, histórico e registros antes do encaminhamento. | Nenhum marcador sai do dispositivo ou aparece em registros persistentes durante a análise local. |
| Como medir acertos e danos no contexto brasileiro? | Separar casos legítimos e fraudulentos rotulados, com exemplos de bancos, entregas, serviços públicos e Pix. Reservar domínios distintos para validação. | Publicar tamanho da amostra, versão das regras, fraudes detectadas sobre o total de fraudes, alertas indevidos sobre o total legítimo e casos inconclusivos por canal. |

**Limite da pesquisa:** as fontes selecionadas não oferecem um ensaio comum de links em português brasileiro, com a mesma amostra em Android e iOS. Também não verificamos instalação, preços, disponibilidade no Brasil ou consumo de bateria dos fluxos propostos. Antes de ampliar permissões, vale medir quanto o compartilhamento explícito e uma explicação melhor do alerta já resolvem.

## Sources


[1] https://support.avast.com/avast/en/ww/home/current/solutions/one-scam-guardian-faqs — Avast One Scam Guardian Pro - FAQs

[2] https://support.avg.com/SupportArticleView?l=en&sfdcIFrameOrigin=null&supportType=home&urlName=use-android-avg-scam-guardian — Using Scam Guardian Pro in AVG AntiVirus | AVG

[3] https://support.avg.com/SupportArticleView?l=en&urlName=use-ios-avg-scam-guardian — Using Scam Guardian Pro in AVG Mobile Security | AVG

[4] https://www.bitdefender.com/consumer/support/answer/42907 — A Guide to Bitdefender Scam Protection for Android

[5] https://www.bitdefender.com/consumer/support/answer/91036 — A Guide to Bitdefender Scam Protection for iOS

[6] https://help.eset.com/ems/12/en-US/antiphishing.html — Anti-Phishing | ESET Mobile Security for Android 12 | ESET Online Help

[7] https://www.eset.com/us/home/mobile-security-ios — ESET Mobile Security for iOS | ESET

[8] https://support.google.com/android/answer/2812853?hl=en — Use Google Play Protect to help keep your apps safe & your data private - Android Help

[9] https://support.kaspersky.com/us/kaspersky-for-android/127528 — Safe Browsing

[10] https://support.kaspersky.com/kaspersky-for-ios/2.109/197525 — About Phishing & Malware Filter

[11] https://www.malwarebytes.com/mobile — Best Mobile Security App for Android and iOS | Malwarebytes

[12] https://learn.microsoft.com/en-us/intune/device-security/microsoft-defender/configure-web-protection-android — Configure Defender for Endpoint web protection on Android devices in Microsoft Intune - Microsoft Intune | Microsoft Learn

[13] https://learn.microsoft.com/en-us/defender-endpoint/ios-configure-features — Configure Microsoft Defender for Endpoint on iOS features - Microsoft Defender for Endpoint | Microsoft Learn

[14] https://support.norton.com/sp/en/us/home/current/solutions/v20251204221651206 — Reporting a junk or scam phone call to Norton using Norton 360 mobile app

[15] https://docs.sophos.com/esg/sixm-android/help/en-us/Features/LinkChecker/index.html — Link Checker - Sophos Intercept X for Mobile help (Android)

[16] https://docs.sophos.com/fusion/mobile/mobile-threat-defense/en-us/AdminHelp/Policies/MTDIOS/WebFiltering/index.html — Web Filtering configuration (Mobile Threat Defense policy for iOS) - Sophos Mobile Threat Defense

[17] https://av-comparatives.org/tests/mobile-security-review-2026 — Mobile Security Review 2026 - AV-Comparatives

[18] https://av-test.org/en/antivirus/mobile-devices/android/may-2026 — Test antivirus software for Android - May 2026 | AV-TEST

[19] https://av-comparatives.org/tests/mobile-security-review-2025 — Mobile Security Review 2025 - AV-Comparatives

[20] https://www.av-test.org/en/antivirus/mobile-devices/android/july-2020/malwarebytes-security-3.7-202912 — Test Malwarebytes Security 3.7 for Android (202912) | AV-TEST
