# Assinatura do APK e Google Play

## Compilação atual

O workflow de `Bittergiggle3` gera somente o APK para instalação direta. Ele não gera AAB, não chama a API da Google Play e não precisa da chave de upload da Play Store.

## Nova chave do APK

O APK deste repositório é assinado com uma chave nova e exclusiva do Bittergiggle3, armazenada como secrets do GitHub Actions:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`

O arquivo P12 e a senha não ficam no código-fonte. Consulte [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md) para configurar os dois secrets e guardar uma cópia de segurança.

Fingerprint SHA-256 do novo certificado:

`53f5bff71cddaf9702a4f9a083287ddd8d2f42104ad7498d0ac2dc4f889e04f7`

O workflow compara o fingerprint antes da compilação e valida novamente o APK final.

## Compatibilidade com versões antigas

A nova chave é diferente do certificado das versões antigas. Portanto, o Android não aceitará a primeira instalação assinada com a nova chave como atualização por cima do aplicativo anterior.

Será necessário desinstalar a versão antiga antes de instalar o primeiro APK novo. Isso pode remover os dados locais do aplicativo. Depois da migração inicial, as futuras versões do Bittergiggle3 devem continuar usando a mesma chave nova para permitir atualizações normais.

## Chave de upload da Google Play

Uma chave de upload separada só será necessária quando o projeto voltar a gerar um AAB para enviar ao Play Console. Ela não é necessária para compilar ou instalar o APK atual.

Quando houver necessidade de publicar na Google Play, será preciso reintroduzir uma variante Play e usar a chave de upload cadastrada no Play Console. Com o Play App Signing ativado, a chave de assinatura do app mantida pelo Google é diferente da chave de upload.

**Não confunda** a chave de assinatura do APK distribuído diretamente com a chave de upload da Play Store: são funções diferentes.
