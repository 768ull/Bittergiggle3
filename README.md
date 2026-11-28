# Bittergiggle for Android — 1.4.7

Aplicativo Android nativo do Bittergiggle, com arte estática e trilha sonora extraídas dos pacotes originais incluídos neste repositório.

## Recursos

- A imagem estática e a música são extraídas durante a compilação e ficam dentro do APK. O aplicativo não precisa baixá-las da internet para exibi-las ou reproduzi-las.
- O botão de câmera salva somente a imagem estática original, sem as bordas pretas e sem os botões da interface, em `Pictures/Bittergiggle`.
- O botão de download salva a trilha sonora em `Downloads/Bittergiggle`, mantendo a extensão de áudio correta.
- Controle de velocidade do áudio entre 0,5× e 2×, com a preferência salva no aparelho.

## Compilação

A compilação está preparada no GitHub Actions em **Actions → Build Bittergiggle Android 1.4.7**. A execução é manual.

O workflow gera somente o APK de instalação direta. Não gera AAB e não exige credenciais da Google Play. Antes da primeira execução, configure os secrets descritos em [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

O workflow também confere se a arte, a trilha sonora e os metadados de download estão incluídos nos recursos compilados do APK.

## Assinatura

O Bittergiggle3 usa uma chave nova, exclusiva deste repositório. A primeira instalação com essa chave não atualiza por cima das versões antigas assinadas com outra chave: será necessário desinstalar o aplicativo anterior antes, o que pode apagar dados locais. Depois da migração, mantenha a mesma chave em todas as compilações futuras.

O arquivo P12 e a senha devem permanecer fora do repositório público e ser guardados em backup. Consulte [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Versão

Android 1.4.7 — package name `com.bittergiggle.android`, versionCode 13.

O workflow valida o APK e suas assinaturas V1/V2/V3, gera o sidecar V4 `.idsig` e checksums, e pode publicar a Release após as validações.

## Histórico de compilações

Consulte [a análise das 23 compilações Android que deram certo](ANALISE-COMPILACOES-BEM-SUCEDIDAS.md) para ver os workflows e fingerprints confirmados no histórico do repositório original. O fingerprint histórico é apenas uma referência antiga; o Bittergiggle3 valida seu próprio certificado.
