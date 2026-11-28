# Análise das compilações Android bem-sucedidas do Bittergiggle

Data da análise: 28/11/2026.

Esta análise considera as execuções Android que terminaram com `conclusion: success` no repositório original `768ull/Bittergiggle`. Execuções de Windows, iPhone, ROMs e outros workflows foram excluídas. Execuções canceladas e com falha não foram usadas como modelo de compilação.

## 1. Resultado da análise do histórico

Foram encontradas 23 compilações Android bem-sucedidas no histórico consultado:

| Execução | Resultado |
|---|---|
| [#45 — 46056797434](https://github.com/768ull/Bittergiggle/actions/runs/46056797434) | APK + AAB, validação e publicação concluídas |
| [#44 — 46056331873](https://github.com/768ull/Bittergiggle/actions/runs/46056331873) | APK + AAB, validação e publicação concluídas |
| [#40 — 46047282661](https://github.com/768ull/Bittergiggle/actions/runs/46047282661) | Compilação Android concluída |
| [#39 — 46042868719](https://github.com/768ull/Bittergiggle/actions/runs/46042868719) | Compilação Android concluída |
| [#38 — 46041076902](https://github.com/768ull/Bittergiggle/actions/runs/46041076902) | Compilação Android concluída |
| [#37 — 46035805389](https://github.com/768ull/Bittergiggle/actions/runs/46035805389) | Compilação Android concluída |
| [#36 — 46030634689](https://github.com/768ull/Bittergiggle/actions/runs/46030634689) | Compilação Android concluída |
| [#35 — 46022337955](https://github.com/768ull/Bittergiggle/actions/runs/46022337955) | Compilação Android concluída |
| [#34 — 46019986019](https://github.com/768ull/Bittergiggle/actions/runs/46019986019) | Compilação Android concluída |
| [#33 — 46018130670](https://github.com/768ull/Bittergiggle/actions/runs/46018130670) | Compilação Android concluída |
| [#32 — 46015784191](https://github.com/768ull/Bittergiggle/actions/runs/46015784191) | APK + AAB e publicação concluídos |
| [#30 — 46012742409](https://github.com/768ull/Bittergiggle/actions/runs/46012742409) | Compilação Android concluída |
| [#29 — 46010804800](https://github.com/768ull/Bittergiggle/actions/runs/46010804800) | Compilação Android concluída |
| [#28 — 46009554368](https://github.com/768ull/Bittergiggle/actions/runs/46009554368) | Compilação Android concluída |
| [#27 — 46008941605](https://github.com/768ull/Bittergiggle/actions/runs/46008941605) | Compilação Android concluída |
| [#26 — 46007914367](https://github.com/768ull/Bittergiggle/actions/runs/46007914367) | Compilação Android concluída |
| [#25 — 46006147039](https://github.com/768ull/Bittergiggle/actions/runs/46006147039) | Compilação Android concluída |
| [#21 — 46003736334](https://github.com/768ull/Bittergiggle/actions/runs/46003736334) | Compilação Android concluída |
| [#20 — 46002628689](https://github.com/768ull/Bittergiggle/actions/runs/46002628689) | Compilação Android concluída |
| [#15 — 45995190464](https://github.com/768ull/Bittergiggle/actions/runs/45995190464) | Compilação Android concluída |
| [#14 — 45994416031](https://github.com/768ull/Bittergiggle/actions/runs/45994416031) | Compilação Android concluída |
| [#12 — 45993023828](https://github.com/768ull/Bittergiggle/actions/runs/45993023828) | Compilação Android concluída |
| [#11 — 45992759480](https://github.com/768ull/Bittergiggle/actions/runs/45992759480) | Compilação Android concluída |

As duas primeiras execuções bem-sucedidas do histórico (#11 e #12) usavam JDK 17 e Gradle 8.9, no fluxo antigo de APK. As 21 execuções bem-sucedidas posteriores usavam JDK 27 e Gradle 9.8.2. As mais recentes (#44 e #45) também construíram e validaram o AAB da Google Play.

## 2. Referência principal: execução #45

A execução #45 foi escolhida como a principal referência, porque é a compilação Android completa mais recente que terminou com sucesso antes das tentativas 1.4.6.

- Commit compilado: `8f65574f530e7ba681de82caa698a06da0da27f4`
- Workflow de referência: `.github/workflows/build-android.yml` nesse commit.
- Runner: `ubuntu-24.04`.
- Java: Temurin JDK 27.
- Android SDK: API 36 e Build Tools 36.0.0.
- Gradle: 9.8.2.
- Ferramentas de mídia: FFmpeg, 7-Zip e Pillow.

### Resultado observado nos logs

**APK**
- Arquivo: `app/build/outputs/apk/debug/app-debug.apk`
- Tamanho observado: 2.324.014 bytes.
- Sidecar de assinatura V4 `.idsig` presente.
- Assinaturas V1, V2 e V3 verificadas.
- SHA-256 do certificado de assinatura do APK:
  `BB:CE:40:FD:0A:A0:CA:55:9A:1D:C5:C5:9D:7B:A6:1C:5F:B9:33:17:9D:15:6C:95:EA:00:BA:0A:AE:05:0B:CC`

**AAB da Google Play**
- Arquivo: `app/build/outputs/bundle/play/app-play.aab`
- Tamanho observado: aproximadamente 2,0 MB.
- Container ZIP, manifesto base e assinatura JAR verificados.
- SHA-256 do certificado de upload da Google Play:
  `A2:CC:08:56:84:D3:2F:96:B8:CD:FE:1B:EA:6F:1C:08:93:0E:E9:39:41:CE:55:CC:96:EF:9D:4B:48:74:01:55`

Esses fingerprints são diferentes, confirmando o uso de duas chaves separadas: a chave de atualização do APK e a chave de upload do AAB.

## 3. Sequência de preparação que passou

As execuções completas recentes seguiram esta ordem:

1. Checkout do código e configuração de JDK 27.
2. Instalação das ferramentas FFmpeg, 7-Zip e Pillow.
3. Extração e auditoria da arte e da trilha sonora dos pacotes originais.
4. Extração do ícone quadrado original do PS Vita em `sce_sys/icon0.png`.
5. Geração dos ícones Android legacy e adaptativos para as densidades mdpi, hdpi, xhdpi, xxhdpi e xxxhdpi, sem adicionar margem ou cortar a imagem.
6. Instalação do Android SDK 36 e Build Tools 36.0.0.
7. Restauração da chave nova e exclusiva do Bittergiggle3 em diretório temporário.
8. Instalação do Gradle 9.8.2.
9. Compilação do APK com `:app:assembleDebug`.
10. Verificação do tamanho, pacote, assinatura e arquivo V4.
11. Publicação do APK, do sidecar V4 e dos checksums.

As etapas do AAB e da chave de upload acima pertencem ao histórico da execução #45, não ao workflow atual do Bittergiggle3.

## 4. O que foi alinhado no Bittergiggle3

O workflow de `Bittergiggle3` foi atualizado para seguir as partes comprovadas pelo histórico:

- JDK 27 com `actions/setup-java@v6`.
- Gradle 9.8.2.
- Android SDK 36 e Build Tools 36.0.0.
- APK padrão usando `:app:assembleDebug`, o mesmo tipo de variante usado nas compilações completas bem-sucedidas.
- A etapa histórica do AAB foi removida do workflow atual, pois a solicitação é gerar somente o APK para instalação direta.
- Validação do APK contra o fingerprint novo e exclusivo do Bittergiggle3 (53f5bff71cddaf9702a4f9a083287ddd8d2f42104ad7498d0ac2dc4f889e04f7).
- A chave de upload da Google Play não é solicitada nem usada na compilação atual.
- Verificação de V1/V2/V3 e presença do sidecar V4.
- Limpeza dos arquivos temporários e dos pacotes-fonte copiados para o runner.

O código Android 1.4.6 atual foi mantido; não substituí o `MainActivity.java` mais recente pela versão anterior 1.4.4, porque isso removeria mudanças posteriores solicitadas no controle de velocidade.

## 5. Observações e limites

- A execução #45 comprovou a ferramenta e o processo para a versão 1.4.4. Ela não comprova ainda que o código 1.4.6 compile; essa confirmação depende de executar o novo workflow.
- A variante `debug` foi usada historicamente para preservar o tamanho do APK acima de 2.000.000 bytes. Ela é assinada com a chave original de atualização, mas a configuração padrão de uma variante Debug pode manter o manifesto depurável. Não alterei esse comportamento sem uma compilação e validação próprias.
- A chave de upload só seria necessária se o projeto voltasse a gerar um AAB para o Play Console. O workflow atual não a exige.
- A chave nova e exclusiva do Bittergiggle3 é privada e precisa ser cadastrada nos dois secrets `ANDROID_KEYSTORE_BASE64` e `ANDROID_KEYSTORE_PASSWORD`; o P12 e a senha não são adicionados ao repositório público. A primeira instalação com esse certificado exige remover a instalação antiga, pois a assinatura é diferente.

## 6. Diferenças do código 1.4.6 em relação ao último build comprovado

A comparação dos arquivos-fonte mostra que a configuração Gradle manteve a mesma estrutura de assinatura, variantes e opções de empacotamento da versão 1.4.4 comprovada. As alterações de versão são `versionCode 10 → 12` e `versionName 1.4.4 → 1.4.6`.

O `MainActivity.java` atual é maior que o usado no build #45 (aproximadamente 24,6 KB contra 17,3 KB). A versão 1.4.6 inclui a implementação mais recente do painel próprio de velocidade, com métodos adicionais para desenhar as opções e fechar o painel. Mantive esse código, pois substituí-lo pelo código 1.4.4 removeria os ajustes pedidos para a versão nova.

Isso significa que a infraestrutura de compilação já tem uma base comprovada, mas o código do painel 1.4.6 ainda precisa passar pelo primeiro build do repositório novo. Não estou tratando a versão 1.4.6 como compilada antes de esse teste acontecer.

## Conclusão

O workflow do `Bittergiggle3` segue a combinação de JDK, Gradle, SDK, variante APK e verificações observadas nas compilações bem-sucedidas, mantendo as mudanças de código 1.4.6. A dependência do token do repositório privado antigo foi removida. Também retirei a geração do AAB e a chave de upload da Google Play, pois a compilação atual é somente para o APK. O Bittergiggle3 agora usa um novo certificado exclusivo, com fingerprint `53f5bff71cddaf9702a4f9a083287ddd8d2f42104ad7498d0ac2dc4f889e04f7`. Restam apenas dois secrets indispensáveis: `ANDROID_KEYSTORE_BASE64` e `ANDROID_KEYSTORE_PASSWORD`. Como a nova assinatura é diferente da antiga, a instalação antiga precisa ser removida antes da primeira instalação do APK novo. A confirmação final depende de cadastrar os dois secrets e concluir a compilação 1.4.6.
