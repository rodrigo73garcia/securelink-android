# Global Trust Registry — expansão e pré-validação offline

## O que este incremento entrega

Uma fila curada para revisar bancos, bolsas de valores, loterias, apostas de quota fixa e exchanges cripto. As sementes são **candidatas**, não uma relação exaustiva de instituições nem um ranking. Nenhuma é promovida, assinada, instalada ou enviada. O catálogo de fontes registra links para consulta, não redistribui tabelas, pontuações, resultados de API nem documentos de terceiros. A presença num registro local não implica autorização em outra jurisdição, e nenhuma identidade, autorização ou classificação é garantia de segurança.

O app continua lendo `android/app/src/main/assets/brands/br.json`. `tools/build_registry.py` continua gerando `trust-registry/registry.br.json` apenas dessa base legada. A fila não alimenta o gerador, não é uma allowlist e não participa do veredito do Android.

## Executar e interpretar

Requer Python 3.9+; sem dependências externas. Na raiz do repo, sem rede:

```sh
python3 tools/validate_candidates.py --as-of 2026-11-30
python3 -m unittest discover -s tools/tests -v
```

Sem `--as-of`, usa a data UTC do dia. Use a mesma data e os mesmos arquivos para reproduzir o relatório. A saída é JSON em stdout, identificada por `artifact_type: candidate_review_only`, com SHA-256 do catálogo, das sementes e do ativo legado para rastreabilidade (não são assinaturas). Códigos: `0` = relatório sem linhas rejeitadas (não significa revisão aprovada); `1` = relatório com linhas rejeitadas; `2` = falha fatal, sem relatório parcial. O CLI não cria nem altera arquivos. Dados inválidos do catálogo ou das sementes interrompem o processo.

O ingresso local opcional recebe **somente hosts** que o usuário escolheu enviar conscientemente, um por linha (`--submissions /caminho/privado/hosts.txt`). Não é integração com o app, telemetria nem leitura de histórico. O limite é 1 MiB por entrada e 10 mil linhas de submissão. O CLI normaliza somente maiúsculas ASCII e fim de linha LF/CRLF; rejeita URLs, caminhos, portas, credenciais, IPs, curingas, espaços, nomes de uso especial conhecidos e IDNs/ACE neste incremento. Hosts rejeitados não são repetidos: apenas número da linha e código. Hosts aceitos **aparecem** no resultado; mantenha o relatório privado (se redirecionar stdout, use `umask 077` e um arquivo local restrito, fora do repo).

Frequência é uma contagem de registros, não de pessoas ou fontes independentes; mil envios não são evidência. Um host já curado continua `unverified_submission` no fluxo de envios e não herda suas evidências. Correspondências usam igualdade de host. A relação pai/filho com a base legada é apenas um aviso delimitado por pontos; não herda confiança. Na comparação legada, um alias com caminho é reduzido ao host e um IP é excluído, com contadores no relatório; não há alteração no ativo existente. A sintaxe não substitui uma Public Suffix List, não identifica domínios registráveis ou infraestrutura compartilhada, não verifica controle e não resolve DNS, consulta RDAP, segue redirects nem abre hosts.

## Registro de evidência e promoção

1. Em `trust-registry/candidates.json`, registre o host exato visto na fonte (`www` e apex são distintos), nome de exibição, categoria, país associado ao registro/operação analisada (`null` se incerto) e observações contendo `source_id` e `observed_at`. Não derive hosts de nomes, tickers ou listas de popularidade. Um host tem no máximo uma linha nesta fila: colisões devem ser investigadas, não fundidas automaticamente.
2. Em `trust-registry/candidate-sources.json`, referencie HTTPS público sem porta explícita, consulta, fragmento ou dados privados. Informe o `publisher` real (mesmo identificador para republicações/fontes do mesmo controlador), `role`, `redistribution: reference_only`, `snapshot_date` se determinada e `bound_hosts` explícitos nas fontes de vínculo. O CLI trata o catálogo como metadados revisados por pessoas, não como prova criptográfica de autoria ou independência; não exporta o conteúdo da fonte.
3. `domain_binding`: a fonte identifica a entidade e o host exato (ex.: campo *Primary Website* do FDIC ou diretório do MAS). `historical_domain_binding`: um registro datado relata o vínculo no passado, mas nunca conta como evidência atual (ex.: planilha SPA de 15/07/2026). `self_claim`: conteúdo no próprio host, nunca comprovação independente. `discovery`: nome, listagem, ranking ou supervisão sem vínculo confirmado ao host (ex.: WFE, SEC ou CoinGecko). Responder em HTTPS, ter certificado, aparecer em RDAP/CT ou receber tráfego não basta. O CLI destaca ausência de vínculo externo, menos de dois publicadores de domínio distintos no catálogo ou evidência desatualizada. O limite de triagem é de 90 dias para apostas/cripto e 365 dias para os demais (a partir da data do snapshot, quando informada, ou observação). Janela de frescor não demonstra vigência.
4. Uma eventual promoção exige fluxo separado e auditado: revisar o host, a entidade e a jurisdição exatas em duas fontes primárias independentes entre si, incluindo o regulador competente quando aplicável; confirmar vigência, revogações, posse/escopo, infraestrutura compartilhada e permissão de redistribuição; registrar decisão, responsáveis, validade, expiração e revogação. Autodeclaração, espelhos da mesma fonte, estatísticas e votos não preenchem esse requisito. O contador de publicadores no relatório **não** é autorização nem critério suficiente de promoção. Não há comando de promoção neste incremento.

## Domínios sugeridos pelo usuário no app Android

O app pode oferecer **Sugerir domínio para revisão** depois de uma verificação manual offline com resultado limpo. O caminho extrai somente um host DNS público sintaticamente válido, rejeita nomes reservados como `.example`, `.test`, `.invalid`, `.onion` e rótulos punycode/ACE, e nunca envia nada automaticamente: o usuário precisa escolher explicitamente um app no menu de compartilhamento do Android, e apenas a string do host é compartilhada — nunca caminho, query, credenciais ou conteúdo da página. Sugestões entram na mesma fila offline de candidatos descrita acima; não recebem confiança nem prioridade por terem sido enviadas por usuário.

## Escalar com trilha de auditoria

- **Bancos BR/EUA/UE/Ásia:** definir o universo por autoridade, classe e data. Começar com BCB, FDIC, BCE, MAS e HKMA no [inventário](../../trust-registry/data-sources.yml); incluir autoridades nacionais adicionais para os casos fora desses perímetros. Conservar nome legal e identificador do registro local; existência/supervisão sem website explícito é descoberta. Não alegar cobertura completa de uma região heterogênea.
- **Bolsas globais (meta: top 30):** escolher mês fechado e classificar pelo indicador *domestic equity market capitalisation*, em USD, da [WFE](https://www.world-exchanges.org/our-work/statistics/). Documentar desempate, grupos vs. operadores e duplicatas entre mercados, e lacunas antes de alegar cobertura. [Termos WFE](https://www.world-exchanges.org/terms) restringem uso comercial: a amostra atual cita edições e não redistribui ranking ou números; sem direitos confirmados, manter só referências. Registros de bolsas e páginas próprias servem para investigar identidade, não para deduzir posição no ranking.
- **Loterias e apostas:** confirmar operador, produto, jurisdição, licença atual e host exato em fonte pública da autoridade; no Brasil, começar pelo [serviço da SPA/MF](https://www.gov.br/pt-br/servicos/consultar-as-empresas-autorizadas-a-operar-apostas-de-quota-fixa). Os hosts de apostas da amostra são referências históricas, não atestados atuais.
- **Exchanges cripto (meta: top 30):** definir universo spot (não misturar derivativos ou DEX), fornecedor, data, método e desempate. O [ranking CoinGecko](https://www.coingecko.com/en/exchanges) é descoberta; não copiar tabela, notas ou dados de API sem direito de uso apropriado ([termos](https://www.coingecko.com/en/api_terms)). Verificar entidade, jurisdição e domínio em registros como [ESMA MiCA](https://www.esma.europa.eu/esmas-activities/digital-finance-and-innovation/markets-crypto-assets-regulation-mica) e FSA local, separando prestadores autorizados, não conformes e simples registros de white papers. A amostra não representa o top 30.

## Licenças e integração futura

O [`LICENSE`](../../LICENSE) contém textos/avisos de MIT, Apache 2.0 e GPLv3; não inferir uma escolha entre licenças nem que esses avisos cobrem bases de terceiros. Antes de qualquer base redistribuída ou uso comercial, resolver a abrangência do licenciamento do código e revisar termos específicos dos dados, atribuição e restrições aplicáveis. Este incremento não altera a licença do projeto.

Uma integração futura precisa de decisão de promoção separada, formato distinto e assinado para publicação, verificação de assinatura/frescor, rollback e revogação. O consumidor nunca deve carregar `candidate_review_only` como confiança nem desativar heurísticas ou bloqueios por identidade oficial. O fluxo de aprendizagem futuro deve ser opt-in, permitir exclusão e não compartilhar histórico/queries; nenhum desses mecanismos é habilitado no app por este incremento.
