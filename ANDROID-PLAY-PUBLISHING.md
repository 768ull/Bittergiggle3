# Assinatura do APK e Google Play

## Compilação atual

O workflow de `Bittergiggle3` gera somente o APK para instalação direta. Ele não gera um AAB, não chama a API da Google Play e não precisa da chave de upload da Play Store.

## Chave do APK distribuído diretamente

O APK usado para atualizar instalações existentes é assinado com o keystore original `bittergiggle-release.p12`, alias `bittergiggle-release`.

Essa chave é preservada e o workflow compara o certificado com o fingerprint conhecido da versão 1.4.4 antes de compilar. Não gere outra chave para o APK principal: isso impediria o Android de aceitar a atualização por cima da instalação assinada com o certificado antigo.

Configure os segredos `ANDROID_KEYSTORE_BASE64` e `ANDROID_KEYSTORE_PASSWORD` conforme [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Chave de upload da Google Play

A chave separada `bittergiggle-play-upload.p12` só é necessária quando o projeto voltar a gerar um AAB para enviar ao Play Console. Ela não é necessária para compilar ou instalar o APK atual.

Quando houver necessidade de publicar na Google Play, será preciso reintroduzir uma variante Play e a chave de upload cujo certificado está cadastrado no Play Console. Com o Play App Signing ativado, a chave de assinatura do app é mantida pelo Google e é diferente da chave de upload.

**Não confunda** a chave de atualização do APK com a chave de upload da Play Store: elas têm funções diferentes.
