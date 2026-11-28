# Configuração única do GitHub Actions

Este repositório é público. **Nunca envie arquivos .p12, .jks, senhas, certificados privados ou tokens para os arquivos do Git.**

## Único segredo necessário

No repositório `768ull/Bittergiggle3`, abra:

**Settings → Secrets and variables → Actions → New repository secret**

Cadastre:

| Nome | Valor |
|---|---|
| `BITTERGIGGLE_PRIVATE_REPO_TOKEN` | Um token fine-grained com acesso somente ao repositório privado `768ull/Bittergiggle` e permissão **Contents: Read-only**. |

O token é usado pelo Actions para ler os cinco pacotes originais e baixar os backups das duas chaves das Releases privadas do repositório original. O workflow só coloca os keystores temporariamente no runner, valida as senhas, aliases e fingerprints, e os remove ao fim da execução do runner.

## Criar o token fine-grained

1. No GitHub, abra **Settings → Developer settings → Personal access tokens → Fine-grained tokens**.
2. Crie um token com o proprietário `768ull`.
3. Em **Repository access**, escolha **Only select repositories** e selecione apenas `Bittergiggle`.
4. Em **Repository permissions**, conceda **Contents: Read-only**. A permissão Metadata é incluída automaticamente.
5. Copie o token e cadastre-o como o segredo `BITTERGIGGLE_PRIVATE_REPO_TOKEN` em `Bittergiggle3`.

Não coloque o token no README, nos arquivos do projeto, em commits, no workflow ou em mensagens.

## Executar a compilação

Depois de salvar o segredo:

1. Abra **Actions** no repositório.
2. Selecione **Build Bittergiggle Android 1.4.6**.
3. Clique em **Run workflow**.
4. Mantenha `publish_release` ligado para publicar a Release após todas as verificações. Desligue-o para gerar somente os artefatos da execução.

Se o segredo estiver ausente ou não tiver acesso ao repositório privado, a execução para antes de compilar. Isso é intencional: não haverá assinatura de depuração ou geração silenciosa de chaves substitutas.

## Onde ficam as chaves

Os backups permanecem nas Releases privadas do repositório original:

- `bittergiggle-android-signing-key`: chave principal do APK.
- `bittergiggle-android-play-upload-key`: chave de upload para a Google Play.

**Não copie esses arquivos para este repositório público nem para a pasta do projeto.**