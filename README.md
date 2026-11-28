# Bittergiggle for Android — 1.4.6

Projeto Android nativo do Bittergiggle, com controles de áudio e arte extraídos dos pacotes originais incluídos neste repositório.

## Compilação

A compilação está preparada no GitHub Actions em **Actions → Build Bittergiggle Android 1.4.6**. A execução é manual.

O workflow gera somente o APK de instalação direta. Não gera AAB e não exige credenciais da Google Play. Antes da primeira execução, configure os dois segredos de assinatura descritos em [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Assinatura

O APK usa a chave original de atualização para manter compatibilidade com instalações anteriores. Não substitua essa chave por uma nova sem aceitar desinstalar o app antigo.

Consulte [ANDROID-PLAY-PUBLISHING.md](ANDROID-PLAY-PUBLISHING.md) para entender a diferença entre a chave do APK e a chave de upload da Play Store.

## Versão-alvo

Android 1.4.6 — package name `com.bittergiggle.android`, versionCode 12.

O workflow valida o APK e suas assinaturas V1/V2/V3 e gera o sidecar V4 `.idsig` e checksums. Os arquivos são publicados como artefatos da execução; a Release do GitHub pode ser publicada ao fim da validação.

## Histórico de compilações

Consulte [a análise das 23 compilações Android que deram certo](ANALISE-COMPILACOES-BEM-SUCEDIDAS.md) para ver os workflows e fingerprints de assinatura confirmados nos logs do repositório original.
