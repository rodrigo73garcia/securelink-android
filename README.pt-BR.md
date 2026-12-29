# SecureLink para Android

[English](README.md) · **Português (Brasil)**

**Recebeu uma mensagem estranha?** Selecione o texto, toque em Compartilhar → SecureLink. Se não houver essa opção, copie a mensagem e toque em **Colar e verificar** no app. A análise começa na hora, sem abrir o endereço. Não precisa mudar de navegador, fazer cadastro ou pagar.

[Versões assinadas para Android 7+](https://github.com/rodrigo73garcia/securelink-android/releases) · [Guia do Play Protect](docs/security/play-protect.md#português-brasil)

A série 0.6 é experimental. Em **Assets**, escolha o APK da versão desejada. Mantenha o Play Protect ligado. Se houver bloqueio de instalação ou de acesso a configurações restritas, não contorne a proteção. Use a verificação manual se o acesso às notificações não estiver disponível.

## Quer receber avisos sem mudar de navegador?

Toque em **Quero receber avisos**. Leia e aceite apenas se desejar. O Android pode pedir autorização para exibir avisos e, separadamente, para ler notificações. Se permitido, escolha SecureLink na tela do sistema e volte ao app. Para parar, desligue os avisos no SecureLink e revogue o acesso no Android.

O acesso fornecido pelo sistema é amplo e pode incluir dados sensíveis. O recurso seleciona prévias de WhatsApp, WhatsApp Business, Telegram e Signal para análise local. Não mantém arquivo de conversas ou envia mensagens para servidores. Não vê a conversa inteira, mensagens sem prévia ou todo anexo. Pode haver atraso, omissões e falsos alarmes. Não bloqueia o toque. O sistema pode registrar os avisos genéricos em seu histórico.

## Se a mensagem não tiver link

A análise procura combinações como número novo e pedido de dinheiro, falsa central pedindo acesso à tela ou pedido de transferência para “conta segura”. São indícios, não confirmação de fraude. Na tela inicial, toque em **Já paguei ou enviei um código. E agora?** para consultar os passos sem internet.

## Como interpretar o resultado

- Se houver risco, não abra, não pague e não envie códigos. Ligue para um número que você já conhecia. Se pagou por engano, procure o banco imediatamente por canal independente.
- Um caractere invisível pode ser formatação legítima. A análise local procura também domínios parecidos e padrões de golpe. Não encontrar sinais não é garantia de segurança. Até seis destinos por texto; análise parcial indicada. Verifique o destinatário de um Pix no banco.
- Use a câmera ou uma imagem para ler QR. Não há OCR de conversas nesta versão. Para conferir links que o Android enviar ao app, configure-o opcionalmente como navegador padrão e escolha um navegador de saída. Ele mostra a decisão antes de abrir. WebViews, links verificados de outros aplicativos e a barra do navegador podem passar fora do SecureLink.
- A base de referência é provisória e não autoriza sites. O serviço antigo de lista remota foi desativado. O app não consulta um servidor de reputação. Seguir redirecionamentos de um link isolado é uma opção manual: faz contato com o destino, revela seu IP e pode consumir links de uso único. Sugerir um domínio abre o compartilhamento do Android apenas para o host, sem envio automático. Não envie dados pessoais.

## Compilação e testes

A versão v0.6.0-beta.3 do app Android usa Kotlin. O [núcleo Rust](core/Cargo.toml) é separado; o Android pode carregá-lo se estiver incluído no APK, mas ele não vem no APK publicado dessa versão. A compilação Android comum não exige Rust nem NDK.

Use JDK 17, Android SDK Platform 34 e Build Tools 34.0.0. Defina `ANDROID_HOME` ou configure `sdk.dir` em `android/local.properties`. O app tem API 34 como alvo e funciona a partir da API 24. Na raiz do repositório:

```bash
(cd android && ./gradlew assembleDebug testDebugUnitTest)
```

O APK de depuração fica em `android/app/build/outputs/apk/debug/app-debug.apk`. Para compilar uma versão assinada, a manutenção fornece `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD` via ambiente ou pelo arquivo local não rastreado `android/keystore.properties`, depois roda `./gradlew assembleRelease` em `android/`. O [workflow de release](.github/workflows/ci.yml) verifica a assinatura e publica o APK assinado para tags `v*`. Nunca faça commit de chaves ou credenciais.



## Contribuições e licenciamento

- Use as [Issues do GitHub](https://github.com/rodrigo73garcia/securelink-android/issues) para bugs e sugestões. Consulte o [guia de contribuição](CONTRIBUTING.md) e a [política de segurança](SECURITY.md). Não publique links ativos de phishing, credenciais ou dados pessoais.
- O [manifesto do núcleo Rust](core/Cargo.toml) declara MIT. O arquivo [LICENSE](LICENSE) na raiz contém avisos MIT, Apache-2.0 e GPL, e a [configuração de build Android](android/app/build.gradle.kts) não declara uma licença específica para o app. Não deduza pelo README qual licença cobre cada componente ou se é possível escolher entre elas; confirme os termos aplicáveis com a manutenção antes de redistribuir.