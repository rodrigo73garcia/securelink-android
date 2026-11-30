# SecureLink para Android

[English](README.md) · **Português (Brasil)**

O SecureLink verifica se há sinais de phishing em links antes de encaminhá-los ao navegador que você escolher. Também permite analisar QR codes e links que você cola ou compartilha. É gratuito, sem cadastro e sem anúncios.

[Baixar o APK assinado · GitHub Releases](https://github.com/rodrigo73garcia/securelink-android/releases/latest) · [Google Play Protect e verificação do APK](docs/security/play-protect.md#português-brasil)

## Como instalar e começar

1. No Android 7.0 ou superior (API 24+), abra a [versão mais recente no GitHub](https://github.com/rodrigo73garcia/securelink-android/releases/latest). Na seção **Assets**, baixe `securelink-v<versão>.apk`, não o arquivo de código-fonte. O projeto distribui o APK assinado no GitHub, não no Google Play.
2. Mantenha o Play Protect ativado. Se ele oferecer uma verificação do APK, aguarde o resultado. Se indicar que o app é nocivo ou bloquear a instalação, pare e [siga o guia do Play Protect](docs/security/play-protect.md#português-brasil). Uma assinatura válida não invalida um alerta.
3. Abra o SecureLink, toque em **Ativar proteção — 1 toque** e defina o app como navegador padrão no Android. Escolha o navegador instalado que deve abrir os links. Também é possível usar **Testar um link** ou **Compartilhar → SecureLink** sem mudar o navegador padrão.

## O que o app verifica

- **Domínios parecidos com os oficiais.** O app procura caracteres enganosos em domínios internacionalizados, grafias parecidas com marcas e nomes de marcas combinados com termos usados como isca. Só para ilustrar: `аpple.example` começa com um `а` cirílico, `paypa1.example` troca o `l` final pelo dígito `1` e `microsoft-login.example` acrescenta um termo de login. Todos usam o sufixo reservado `.example`: não são links ativos de phishing nem exemplos com veredito garantido ([RFC 2606](https://www.rfc-editor.org/rfc/rfc2606)).
- **Outros sinais de risco.** A análise local considera sinais como endereços IP no lugar de domínios, URLs ofuscadas, termos suspeitos e encurtadores conhecidos. O app consulta uma lista local de bloqueio quando há uma disponível. O APK v0.5.0 não traz essa lista, e a URL configurada para atualização retorna HTTP 404; não conte com a atualização automática nessa versão.
- **QR Shield.** Escaneie com a câmera, selecione uma imagem ou compartilhe uma imagem com o SecureLink. A leitura do QR é local. O app verifica links e identifica outros conteúdos, como dados de Wi-Fi e de pagamentos Pix, sem abrir nem executar nada automaticamente. Reconhecer um código Pix não confirma o destinatário.

O verificador Android usa a [lista de marcas incluída no APK](android/app/src/main/assets/brands/br.json), com entradas brasileiras e internacionais. O [Global Trust Registry](trust-registry/) é uma expansão dos dados em etapas, não uma indicação de cobertura adicional na v0.5.0.

## O que o app pode ou não interceptar

Quando o Android envia um link HTTP(S) ao SecureLink como navegador padrão, o app analisa o link localmente. Links de baixo risco seguem para o navegador escolhido; links suspeitos mostram os motivos do alerta antes de você decidir o que fazer. Um resultado de baixo risco **não** prova que o site é seguro.

O SecureLink não intercepta links abertos em WebViews ou navegadores embutidos em outros apps, endereços digitados diretamente no navegador ou Android App Links verificados que abrem direto em outro app. Use **Compartilhar → SecureLink** quando a opção estiver disponível ou cole o endereço em **Testar um link**. O SecureLink não é uma VPN e não inspeciona o tráfego do navegador.

## Privacidade e uso da rede

O veredito inicial do link e a leitura de QR funcionam no aparelho, sem cadastro, API paga ou envio a um serviço de análise de URLs. A opção **Também seguir redirecionamentos**, em **Testar um link**, faz requisições de rede aos destinos verificados; deixe-a desmarcada para uma análise offline. O app também tenta baixar a lista de bloqueio via HTTPS quando há conexão. Ele não instala certificados próprios, não descriptografa HTTPS e não lê SMS nem notificações de outros apps.

## Sugerir um domínio para revisão

Se uma verificação manual offline resultar em verdict limpo para um host que ainda não está na lista de marcas embarcada, **Testar um link** mostra o botão **Sugerir domínio para revisão**. Ele não envia nada automaticamente: ao escolher **Compartilhar nome do domínio**, o menu de compartilhamento do Android abre e apenas o host DNS — nunca o caminho, a query, credenciais ou o conteúdo da página — pode ser compartilhado. Uma sugestão é um pedido de revisão, não verificação e não uma decisão de confiança.

## Compilação e testes

A versão v0.5.0 do app Android usa Kotlin. O [núcleo Rust](core/Cargo.toml) é separado; o Android pode carregá-lo se estiver incluído no APK, mas ele não vem no APK publicado dessa versão. A compilação Android comum não exige Rust nem NDK.

Use JDK 17, Android SDK Platform 34 e Build Tools 34.0.0. Defina `ANDROID_HOME` ou configure `sdk.dir` em `android/local.properties`. O app tem API 34 como alvo e funciona a partir da API 24. Na raiz do repositório:

```bash
(cd android && ./gradlew assembleDebug testDebugUnitTest)
```

O APK de depuração fica em `android/app/build/outputs/apk/debug/app-debug.apk`. Para compilar uma versão assinada, a manutenção fornece `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD` via ambiente ou pelo arquivo local não rastreado `android/keystore.properties`, depois roda `./gradlew assembleRelease` em `android/`. O [workflow de release](.github/workflows/ci.yml) verifica a assinatura e publica o APK assinado para tags `v*`. Nunca faça commit de chaves ou credenciais.

Para um teste manual, cole `https://example.com` ou um dos exemplos com `.example` em **Testar um link**, deixe a opção de redirecionamento desmarcada e confira o veredito sem abrir o destino. Se alterar o núcleo Rust, rode `cargo test --manifest-path core/Cargo.toml` separadamente.

## Contribuições e licenciamento

- Use as [Issues do GitHub](https://github.com/rodrigo73garcia/securelink-android/issues) para bugs e sugestões. Consulte o [guia de contribuição](CONTRIBUTING.md) e a [política de segurança](SECURITY.md). Não publique links ativos de phishing, credenciais ou dados pessoais.
- O [manifesto do núcleo Rust](core/Cargo.toml) declara MIT. O arquivo [LICENSE](LICENSE) na raiz contém avisos MIT, Apache-2.0 e GPL, e a [configuração de build Android](android/app/build.gradle.kts) não declara uma licença específica para o app. Não deduza pelo README qual licença cobre cada componente ou se é possível escolher entre elas; confirme os termos aplicáveis com a manutenção antes de redistribuir.
