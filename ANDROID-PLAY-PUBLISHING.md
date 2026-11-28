# Assinatura Android e Google Play

## 1. APK distribuído diretamente

O APK usado para atualizar instalações existentes é assinado com o keystore original `bittergiggle-release.p12`, alias `bittergiggle-release`.

Essa chave é preservada e o workflow compara o certificado com o fingerprint conhecido da versão 1.4.4 antes de compilar. Não gere outra chave para o APK principal: isso impediria o Android de aceitar a atualização por cima da instalação assinada com o certificado antigo.

## 2. AAB enviado à Google Play

O AAB é assinado com um keystore separado, `bittergiggle-play-upload.p12`, alias `bittergiggle-play-upload`. O workflow valida o fingerprint do certificado antes de criar o AAB.

A chave de upload é uma credencial de assinatura do AAB; ela não é um token de acesso à API da Google Play. O workflow não precisa de credenciais da API da Play Store para compilar e gerar o AAB.

**Importante:** o certificado de upload precisa ser o que está cadastrado no Play Console. Se ele for trocado, o Play Console pode rejeitar o AAB. Quando o Play App Signing está ativado, a chave de assinatura do app é mantida pelo Google e é diferente da chave de upload que assina o AAB.

## 3. Onde ficam os segredos

Os dois keystores e suas senhas são adicionados ao repositório `Bittergiggle3` como quatro GitHub Actions secrets criptografados:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_PLAY_UPLOAD_KEYSTORE_BASE64`
- `ANDROID_PLAY_UPLOAD_KEYSTORE_PASSWORD`

O workflow decodifica os arquivos somente no runner temporário, valida alias e fingerprint, e apaga os arquivos ao final. Nenhum keystore ou senha é gravado no Git.

Consulte [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md) para configurar os segredos.

## 4. Quando criar uma chave de upload nova

Só faça isso se a chave atual foi perdida, exposta, ou se você decidiu explicitamente substituí-la. Para um app que já usa Play App Signing, crie a nova chave, exporte o certificado público PEM e solicite **Request upload key reset** na página de integridade/assinatura do app no Play Console. Depois da aprovação, substitua o segredo de upload e atualize o fingerprint esperado.

Uma nova chave de upload não substitui a chave de assinatura do APK distribuído diretamente. Também não altere a chave principal do APK para resolver uma troca da chave de upload da Play.
