# Bittergiggle para Google TV e Android TV

## Um APK para vários dispositivos

A versão 1.5.23 mantém o mesmo applicationId do aplicativo Android e acrescenta a categoria `LEANBACK_LAUNCHER`, o recurso opcional `android.software.leanback` e um banner para o launcher da televisão. O requisito de tela sensível ao toque permanece desativado. Celulares e tablets continuam usando os controles atuais; TVs recebem áreas de foco e controles maiores.

## Controle pela televisão

- **Setas:** mover o foco entre botões e opções.
- **OK / Enter / botão central:** ativar o item destacado.
- **Voltar:** fechar o menu ou a tela atual; no navegador, voltar na página antes de fechar.
- **Play/Pause:** controlar a música ou a mídia aberta quando o controle enviar teclas de mídia.
- **Foco destacado:** a borda clara mostra qual controle será ativado ao apertar OK.

Os controles principais, menus de velocidade, imagem, downloads e links recebem foco de navegação. Páginas de terceiros abertas no navegador interno dependem de oferecer navegação por teclado/D-pad nos próprios elementos da página.

## Usar o telefone como controle remoto

O app oficial Google TV no celular pode funcionar como controle remoto virtual para Google TV e Android TV compatíveis:

1. Conecte o celular e a TV à mesma rede Wi-Fi.
2. Abra o app Google TV no celular.
3. Toque em **TVs próximas**.
4. Escolha a televisão e digite o código mostrado na TV.
5. Toque em **Parear**.

O controle do telefone oferece navegação, comandos de mídia e teclado para digitar. Assim, quando a barra de endereço do navegador do Bittergiggle estiver selecionada, você pode escrever sites e pesquisas pelo telefone. Não é necessário criar um segundo APK nem um aplicativo remoto próprio do Bittergiggle.

## Instalação e publicação

O APK pode ser instalado manualmente em dispositivos compatíveis, respeitando as configurações de segurança da TV. O filtro Leanback permite que o aplicativo seja reconhecido pelo launcher de TV, mas não garante que todos os modelos aceitem a instalação.

A publicação na Google Play para TV é uma etapa separada: os requisitos atuais incluem pacote Android App Bundle e critérios adicionais de qualidade e compatibilidade de TV. Esta alteração prepara o APK para instalação e teste em TVs; não afirma que ele já foi aprovado ou publicado na Play Store.

## Testes necessários

Testar em pelo menos um Google TV e um Android TV físico:
- abrir o Bittergiggle pelo launcher da TV;
- percorrer todos os controles com o direcional;
- abrir e fechar menus usando OK e Voltar;
- navegar no navegador e digitar com o controle remoto do telefone;
- controlar áudio/vídeo e retornar ao painel de downloads;
- verificar legibilidade a distância e áreas seguras da tela.
