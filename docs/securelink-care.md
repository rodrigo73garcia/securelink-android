# SecureLink • ciclo de proteção assistida

## 0.6.0-beta.2 — o que testar

1. Instalação limpa e atualização a partir do APK assinado 0.5.0 (código 143). Verificar o mesmo pacote, certificado e código crescente. O APK debug não substitui o de produção.
2. Sem liberar acesso: colar e compartilhar texto verifica localmente; em modo avião, conferir caso de texto comum, U+200B repetido e URL com letras parecidas. Não abrir destino ao compartilhar. Limpar, girar a tela e conferir que o texto não reaparece. Testar QR, navegador escolhido, PT/EN e fontes a 200% com TalkBack.
3. Aceitar avisos em um telefone de teste. Enviar amostras fictícias por outro aparelho. Comparar prévia completa, mensagem oculta, conversa aberta, grupo ruidoso, modo silencioso e tela bloqueada. Confirmar que o alerta não expõe o texto. Revogar permissões separadamente e desligar no app. Não usar conversas pessoais em relatórios.
4. Medir, em laboratório, mensagens com prévia legível / mensagens enviadas, avisos corretos / prévias de risco, avisos indevidos / prévias benignas e tempo até o aviso. Não inferir eficácia de testes unitários. Validar compreensão com pessoas idosas antes de declarar a interface acessível.

## Referência de domínios

O inventário desta revisão contém 142 fichas e 355 vínculos com 344 hosts distintos. Não confundir ficha de marca, entidade legal, domínio e dispositivo seguro. O gerador não comprova identidade. A limpeza retirou dois aliases repetidos dentro de fichas, um caminho e um IP. Um host pode estar relacionado a mais de um produto. Os 35 candidatos separados não são autorizações. O CI verifica correspondência com a origem, hash, duplicação por ficha, sintaxe, escopo exato e estado provisório. O contrato não permite promover por volume, palavra-chave ou certificado TLS. A listagem remota antiga foi aposentada, não substituída por uma lista vazia. Uma nova fonte precisará de licença de distribuição, validade, assinatura, reversão e testes de indisponibilidade.

## Fila e critérios de avanço

- Antes da próxima beta: validar avisos e revogação em aparelhos reais; medir falsos positivos por idioma e campanha com amostras independentes. Reduzir avisos repetitivos sem liberar automaticamente endereços por popularidade.
- Próximo lote: dados oficiais por host com dois publicadores independentes, revisão humana para pagamentos, expiração e trilha de correções. Nenhum selo enquanto faltar prova.
- Depois: OCR local de capturas selecionadas e orientação pós-golpe; protótipo de extensão de compartilhamento para iOS com os mesmos testes. Filtro DNS e modelos locais só com ganho medido, possibilidade de desativar e orçamento de bateria. Sem autorização para conceder permissões ou interagir com bancos em nome do usuário.
- Reversão: desligar avisos, revogar acesso no Android e restaurar o navegador anterior. Em falha da beta, manter a estável como distribuição padrão e publicar correção baseada na última versão boa, com código maior e mesma assinatura. Não recomendar downgrade forçado nem desinstalação com perda de dados.
