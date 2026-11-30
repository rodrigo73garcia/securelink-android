# SecureLink and Google Play Protect

**English** · [Português (Brasil)](#português-brasil) · [Back to the README](../../README.md)

## If you see a prompt or warning

Download SecureLink only from the [project's GitHub Releases](https://github.com/rodrigo73garcia/securelink-android/releases/latest). **Keep Google Play Protect enabled.** It checks apps from outside the Play Store as well; see [Android Help][android-help-en] and [Google's warning guidance][warning-guide].

| Message | What to do |
| --- | --- |
| **Send app for security check** or an offer to scan | This is a request to evaluate an unfamiliar APK, not a finding that it is harmful. If you're comfortable sending app details to Google, let the check run and wait for the result. If you don't want to send them, cancel the installation. |
| **Harmful app**, **App blocked to protect your device**, or a similar warning or block | Stop the installation and follow Google's instructions. Record the exact message and report it to the maintainers. Don't disable Play Protect or use a different installer to get around the block. A warning is not automatically a false positive. |

An Android prompt to allow installs from a particular source is separate from a Play Protect verdict. Don't treat a signed APK, a hash match, or a successful install on another device as clearance from Google. Follow this guidance even if older release notes suggest turning protection off.

## Verify the APK and report a warning

With `apksigner` from Android SDK Build Tools on your `PATH`, run these commands in the directory containing the downloaded APK (substitute the actual filename):

```bash
apksigner verify --print-certs securelink-v0.5.0.apk
sha256sum securelink-v0.5.0.apk
```

For the [published v0.5.0 APK](https://github.com/rodrigo73garcia/securelink-android/releases/tag/v0.5.0), these are the values from the official release asset. The **file hash** is specific to that APK; the **certificate fingerprint** identifies the signer. If verification fails or a value doesn't match the expected value for your release, don't install the file.

| What to compare | SHA-256 |
| --- | --- |
| v0.5.0 APK file | `662877badebcfc0fe988365954a28be4b9b6a8c27552778483fcf85b464c9fab` |
| Release signing certificate | `0ae2afa16cfb1cebf54dbb6e142c37841d30d40002100771ccc1a4eca7274c92` |

Open a [GitHub issue](https://github.com/rodrigo73garcia/securelink-android/issues) with the exact warning or a redacted screenshot, device model and Android version, install source and GitHub release URL, and the APK filename, package (`com.securelink`), version name/code, file hash and signer fingerprint if available. Don't post credentials, device identifiers, personal data or unredacted logs. For a vulnerability, follow [SECURITY.md](../../SECURITY.md) instead.

## For maintainers: appeal a suspected false positive

1. Reproduce with Play Protect enabled using the exact published APK. Preserve the message, device and Android version, version name/code, file hash, signing certificate fingerprint and release URL. Inspect the shipped manifest and dependencies, and check the behavior against [Google's warning guidance][warning-guide]. Fix any real problem rather than appealing it.
2. If the warning or block appears to be an error after review, use the [official Google Play Protect appeal form][appeal-form]. The form asks for the SHA-256 of the APK uploaded to VirusTotal. Use only the exact **already-public release APK** if an upload is needed; never send unpublished builds, keys or private logs. This is a maintainer step, not a user installation requirement or an app integration.
3. Keep the warning in the install guidance until the issue is understood. A signed release or a filed appeal is not Google approval and does not guarantee a warning will disappear.

## Português (Brasil)

[English](#securelink-and-google-play-protect) · [Voltar ao README](../../README.pt-BR.md)

### Se aparecer uma solicitação ou um alerta

Baixe o SecureLink apenas nas [Releases do projeto no GitHub](https://github.com/rodrigo73garcia/securelink-android/releases/latest). **Mantenha o Google Play Protect ativado.** Ele verifica também apps de fora da Play Store; consulte a [Ajuda do Android][android-help-pt] e as [orientações do Google sobre os alertas][warning-guide].

| Mensagem | O que fazer |
| --- | --- |
| **Enviar app para verificação de segurança** ou oferta de verificação | É um pedido para analisar um APK ainda desconhecido pelo Play Protect, não uma indicação de que ele é nocivo. Se você concordar em enviar detalhes do app ao Google, aguarde o resultado. Se não quiser enviar, cancele a instalação. |
| **App nocivo**, **App bloqueado para proteger seu dispositivo** ou alerta semelhante | Interrompa a instalação e siga as orientações do Google. Anote a mensagem exata e avise a manutenção. Não desative o Play Protect nem use outro instalador para contornar o bloqueio. Um alerta não é necessariamente um falso positivo. |

A permissão do Android para instalar apps de uma determinada fonte é diferente de um veredito do Play Protect. Uma assinatura válida, um hash correspondente ou uma instalação bem-sucedida em outro aparelho não equivalem à aprovação do Google. Siga este guia mesmo se notas antigas de release sugerirem desativar a proteção.

### Verificar o APK e informar um alerta

Com o `apksigner` do Android SDK Build Tools no `PATH`, execute os [comandos acima](#verify-the-apk-and-report-a-warning) na pasta do APK, ajustando o nome do arquivo. Compare o **hash do arquivo** e a **impressão digital do certificado de assinatura** com os valores esperados para a versão; a tabela acima é do APK v0.5.0. Se a verificação falhar ou os valores divergirem, não instale o arquivo.

Abra uma [issue no GitHub](https://github.com/rodrigo73garcia/securelink-android/issues) com a mensagem exata ou uma captura sem dados pessoais, o modelo do aparelho e a versão do Android, a origem da instalação, a URL da release e, se disponíveis, o nome do APK, o pacote (`com.securelink`), o nome/código da versão, o hash do arquivo e a impressão digital do certificado. Não publique credenciais, identificadores do aparelho, dados pessoais nem logs brutos. Para reportar uma vulnerabilidade, siga a [política de segurança](../../SECURITY.md).

### Para a manutenção: contestar um possível falso positivo

1. Reproduza o alerta com o Play Protect ativado e o mesmo APK publicado. Guarde a mensagem, o aparelho e a versão do Android, o nome/código da versão, o hash do arquivo, a impressão digital do certificado e a URL da release. Confira o manifesto e as dependências do APK e compare o comportamento com as [orientações do Google][warning-guide]. Se houver um problema real, corrija-o em vez de contestar.
2. Se o alerta ou bloqueio parecer incorreto após a análise, use o [formulário oficial de contestação do Play Protect][appeal-form]. O formulário pede o SHA-256 do APK enviado ao VirusTotal. Se precisar fazer o envio, use somente o **APK da release que já é público**; nunca envie versões inéditas, chaves ou logs privados. Essa etapa é da manutenção: não é requisito de instalação nem integração do app.
3. Mantenha o aviso nas instruções de instalação até entender o problema. Assinar o APK ou enviar a contestação não significa aprovação do Google nem garante que o alerta desapareça.

[android-help-en]: https://support.google.com/android/answer/2812853?hl=en
[android-help-pt]: https://support.google.com/android/answer/2812853?hl=pt-BR
[warning-guide]: https://developers.google.com/android/play-protect/warning-dev-guidance
[appeal-form]: https://support.google.com/googleplay/android-developer/contact/protectappeals
