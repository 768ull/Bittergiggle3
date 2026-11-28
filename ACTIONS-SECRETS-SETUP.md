# Configuração da nova chave de assinatura do APK

O Bittergiggle3 agora usa uma chave de assinatura nova, exclusiva deste repositório. Ela não depende do keystore antigo nem de credenciais da Google Play.

## Arquivo da chave

Use o pacote **Bittergiggle3-New-Signing-Key.zip** disponibilizado nesta conversa. Ele contém:

- `bittergiggle-release.p12`: keystore PKCS12 privado.
- `ANDROID_KEYSTORE_PASSWORD.txt`: senha do keystore.
- `ANDROID_KEYSTORE_BASE64.txt`: conteúdo Base64 do keystore para cadastrar no GitHub.
- `ANDROID_SIGNING_CERT_SHA256.txt`: fingerprint público usado pelo workflow para validar a assinatura.
- `INSTRUCOES.txt`: estas instruções resumidas.

Guarde uma cópia segura do ZIP. Todas as futuras versões do Bittergiggle3 precisam usar exatamente este mesmo P12 e a mesma senha. Não gere uma nova chave a cada build.

## Cadastrar os dois segredos

No repositório `768ull/Bittergiggle3`, abra **Settings → Secrets and variables → Actions → New repository secret**:

| Nome exato do secret | Valor a cadastrar |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Todo o conteúdo de `ANDROID_KEYSTORE_BASE64.txt` |
| `ANDROID_KEYSTORE_PASSWORD` | Conteúdo de `ANDROID_KEYSTORE_PASSWORD.txt` |

Cadastre os dois como **Repository secrets**. Não coloque o P12, a senha ou o Base64 em commits, Issues, comentários ou arquivos do repositório.

## Fingerprint conferido pelo workflow

`53f5bff71cddaf9702a4f9a083287ddd8d2f42104ad7498d0ac2dc4f889e04f7`

O workflow verifica esse certificado antes de compilar e novamente no APK final. Se não corresponder, a compilação será interrompida.

## Atenção: primeira instalação com a chave nova

A chave nova é diferente da usada nas versões antigas do Bittergiggle. O Android não permite instalar um APK com assinatura diferente por cima do aplicativo antigo.

Antes de instalar o primeiro APK assinado com esta nova chave, será necessário desinstalar a instalação anterior do Bittergiggle. **Isso pode apagar os dados locais do aplicativo**, então faça backup do que for importante antes de desinstalar.

Depois disso, as próximas versões assinadas com esta mesma chave poderão atualizar normalmente.

## Compilação

Depois de cadastrar os dois secrets:

1. Abra **Actions** no repositório.
2. Selecione **Build Bittergiggle Android 1.4.6**.
3. Clique em **Run workflow** e mantenha a branch `main`.

O workflow gera o APK para instalação direta. Ele não gera AAB e não exige chave de upload nem token da Google Play.
