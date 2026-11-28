# Configuração dos segredos do GitHub Actions

O workflow não acessa mais o repositório privado antigo e **não usa token de acesso pessoal**. Os quatro pacotes originais necessários à extração de mídia já estão incluídos em `Bittergiggle3`.

Para assinar os arquivos e manter a compatibilidade com as versões anteriores, o GitHub Actions precisa receber os dois keystores originais por meio de segredos criptografados do próprio repositório.

## Segredos necessários

No repositório `768ull/Bittergiggle3`, abra:

**Settings → Secrets and variables → Actions → New repository secret**

Cadastre estes quatro segredos:

| Nome do segredo | Valor |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Conteúdo Base64 do arquivo `bittergiggle-release.p12` |
| `ANDROID_KEYSTORE_PASSWORD` | Senha do keystore principal do APK |
| `ANDROID_PLAY_UPLOAD_KEYSTORE_BASE64` | Conteúdo Base64 do arquivo `bittergiggle-play-upload.p12` |
| `ANDROID_PLAY_UPLOAD_KEYSTORE_PASSWORD` | Senha do keystore de upload da Google Play |

## Onde encontrar os arquivos

Os backups originais permanecem nas Releases privadas do repositório antigo `768ull/Bittergiggle`:

- Release `bittergiggle-android-signing-key`: `bittergiggle-release.p12` e `ANDROID_KEYSTORE_PASSWORD.txt`.
- Release `bittergiggle-android-play-upload-key`: `bittergiggle-play-upload.p12` e `ANDROID_PLAY_UPLOAD_KEYSTORE_PASSWORD.txt`.

Baixe os dois arquivos P12 e copie cada senha para o segredo correspondente. Não envie os arquivos P12 ou as senhas para commits, Issues, comentários ou para este repositório público.

## Converter os arquivos P12 para Base64

No Linux ou macOS, execute:

```bash
base64 -w 0 bittergiggle-release.p12
base64 -w 0 bittergiggle-play-upload.p12
```

No Windows PowerShell, execute um comando para cada arquivo:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("bittergiggle-release.p12"))
[Convert]::ToBase64String([IO.File]::ReadAllBytes("bittergiggle-play-upload.p12"))
```

Copie a saída de cada comando para o segredo Base64 correspondente. Não compartilhe essa saída em mensagens públicas.

## Executar a compilação

Depois de cadastrar os quatro segredos:

1. Abra **Actions** no repositório.
2. Selecione **Build Bittergiggle Android 1.4.6**.
3. Clique em **Run workflow**.
4. Mantenha `publish_release` ligado para publicar a Release após as verificações; desligue para gerar apenas os artefatos da execução.

O workflow confere os aliases e os fingerprints antes de compilar. Se uma chave não corresponder ao certificado original, a compilação será interrompida em vez de criar uma assinatura incompatível.

**Não é necessário criar nem cadastrar `BITTERGIGGLE_PRIVATE_REPO_TOKEN`.**
