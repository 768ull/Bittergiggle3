# Configuração do segredo de assinatura do APK

O workflow não acessa o repositório privado antigo e **não usa token de acesso pessoal**. Os pacotes originais necessários à extração de mídia já estão incluídos em `Bittergiggle3`.

Esta compilação gera somente o APK para instalação direta. Ela **não gera AAB nem envia arquivos à Google Play**; por isso, nenhuma chave de upload da Google Play é necessária.

## Dois segredos necessários

No repositório `768ull/Bittergiggle3`, abra:

**Settings → Secrets and variables → Actions → New repository secret**

Cadastre:

| Nome do segredo | Valor |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Conteúdo Base64 do arquivo original `bittergiggle-release.p12` |
| `ANDROID_KEYSTORE_PASSWORD` | Senha desse keystore |

## Onde encontrar a chave original

O backup original fica na Release privada `bittergiggle-android-signing-key` do repositório antigo `768ull/Bittergiggle`:

- `bittergiggle-release.p12`
- `ANDROID_KEYSTORE_PASSWORD.txt`

Baixe o arquivo P12 e copie a senha do arquivo TXT para o segundo segredo. Não envie o P12 ou a senha para commits, Issues, comentários ou para este repositório público.

## Converter para Base64

No Linux ou macOS:

```bash
base64 -w 0 bittergiggle-release.p12
```

No Windows PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("bittergiggle-release.p12"))
```

Copie a saída para `ANDROID_KEYSTORE_BASE64`. Não compartilhe essa saída em mensagens públicas.

## Por que essa chave é necessária

O APK 1.4.6 deve manter o mesmo certificado usado pela versão anterior para que o Android aceite a instalação como atualização, sem exigir a desinstalação do aplicativo. O workflow confere o fingerprint original antes de compilar e interrompe o processo se a chave não corresponder.

**Não crie uma chave aleatória para substituir essa chave original.** Isso impediria a atualização por cima da instalação já existente.

## Executar a compilação

Depois de cadastrar os dois segredos:

1. Abra **Actions** no repositório.
2. Selecione **Build Bittergiggle Android 1.4.6**.
3. Clique em **Run workflow**.

Não é necessário cadastrar `BITTERGIGGLE_PRIVATE_REPO_TOKEN`, chave de upload da Google Play ou credenciais da API da Play Store.
