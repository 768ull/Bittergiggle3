# Bittergiggle for Android — 1.4.6

Projeto Android nativo do Bittergiggle, com os controles de áudio e a arte extraídos dos pacotes originais incluídos neste repositório.

## Compilação

A compilação está preparada no GitHub Actions em **Actions → Build Bittergiggle Android 1.4.6**. A execução é manual.

O workflow não acessa mais o repositório privado antigo e não exige token pessoal. Antes da primeira execução, configure somente os quatro segredos de assinatura descritos em [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Assinaturas

- O APK distribuído diretamente é assinado com a chave original de atualização. Ela não deve ser substituída.
- O AAB para a Google Play usa uma chave de upload separada, cujo certificado precisa corresponder ao cadastrado no Play Console.
- As chaves são fornecidas ao Actions por segredos criptografados, sem colocar arquivos privados no Git.

Consulte [ANDROID-PLAY-PUBLISHING.md](ANDROID-PLAY-PUBLISHING.md) antes de alterar qualquer certificado.

## Versão-alvo

Android 1.4.6 — package name `com.bittergiggle.android`, versionCode 12.

O workflow valida as assinaturas e gera APK, sidecar V4 `.idsig`, AAB e checksums. Os arquivos são publicados como artefatos da execução; a publicação de uma Release pode ser ativada no workflow.

## Histórico de compilações

Consulte [a análise das 23 compilações Android que deram certo](ANALISE-COMPILACOES-BEM-SUCEDIDAS.md) para ver os workflows e fingerprints de assinatura que foram confirmados nos logs do repositório original.
