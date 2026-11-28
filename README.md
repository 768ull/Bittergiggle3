# Bittergiggle for Android — 1.4.6

Projeto Android nativo do Bittergiggle, com controles de áudio e arte extraídos dos pacotes originais incluídos neste repositório.

## Compilação

A compilação está preparada no GitHub Actions em **Actions → Build Bittergiggle Android 1.4.6**. A execução é manual.

O workflow gera somente o APK de instalação direta. Não gera AAB e não exige credenciais da Google Play. Antes da primeira execução, configure os secrets descritos em [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Assinatura

O Bittergiggle3 usa uma chave nova, exclusiva deste repositório. A primeira instalação com essa chave não atualiza por cima das versões antigas: será necessário desinstalar o aplicativo anterior antes, o que pode apagar dados locais. Depois da migração, mantenha a mesma chave em todas as compilações futuras.

O arquivo P12 e a senha devem permanecer fora do repositório público e ser guardados em backup. Consulte [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Versão-alvo

Android 1.4.6 — package name `com.bittergiggle.android`, versionCode 12.

O workflow valida o APK e suas assinaturas V1/V2/V3 e gera o sidecar V4 `.idsig` e checksums. Os arquivos são publicados como artefatos da execução; a Release do GitHub pode ser publicada ao fim da validação.

## Histórico de compilações

Consulte [a análise das 23 compilações Android que deram certo](ANALISE-COMPILACOES-BEM-SUCEDIDAS.md) para ver os workflows e fingerprints confirmados no histórico do repositório original. O fingerprint histórico é apenas uma referência antiga; o Bittergiggle3 agora valida seu novo certificado próprio.
