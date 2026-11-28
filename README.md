# Bittergiggle for Android — 1.4.6

Projeto Android nativo do Bittergiggle, com os controles de áudio e a arte extraídos dos pacotes originais.

## Compilação

A compilação está preparada no GitHub Actions em **Actions → Build Bittergiggle Android 1.4.6**. A execução é manual para permitir configurar primeiro o acesso seguro ao repositório-fonte privado.

Antes da primeira execução, siga [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Assinaturas

- O APK distribuído diretamente é assinado com a chave original de atualização. Ela não deve ser substituída.
- O AAB para a Google Play usa uma chave de upload separada, cujo certificado precisa corresponder ao cadastrado no Play Console.
- Os backups das duas chaves permanecem no repositório privado original `768ull/Bittergiggle`; não coloque arquivos de chave no Git.

Consulte [ANDROID-PLAY-PUBLISHING.md](ANDROID-PLAY-PUBLISHING.md) antes de alterar qualquer certificado.

## Versão-alvo

Android 1.4.6 — package name `com.bittergiggle.android`, versionCode 12.

O workflow valida as assinaturas e gera APK, sidecar V4 `.idsig`, AAB e checksums. Os arquivos são publicados como artefatos da execução; a publicação de uma Release pode ser ativada no workflow.

## Histórico de compilações

Consulte [a análise das 23 compilações Android que deram certo](ANALISE-COMPILACOES-BEM-SUCEDIDAS.md) para ver os workflows e fingerprints de assinatura que foram confirmados nos logs do repositório original.
