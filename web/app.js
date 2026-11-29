/* Bittergiggle Web 1.0.0 — comportamento espelhado no Bittergiggle Android 1.5.19. */
(() => {
  'use strict';

  const $ = (id) => document.getElementById(id);

  const SPEEDS = [0.50, 0.75, 1.00, 1.25, 1.50, 1.75, 2.00];
  const SPEED_LABELS = ['0,5×', '0,75×', '1,0×', '1,25×', '1,5×', '1,75×', '2,0×'];

  const CREATOR_LINKS = [
    ['Devlog original (versão AMP)', 'Publicação em que o criador conta como Bittergiggle chegou ao PS3.', 'https://itch.io/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play.amp'],
    ['Devlog original + comentários', 'A mesma publicação, na página do itch.io com a área de comentários.', 'https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play#comments'],
    ['Bittergiggle — página de downloads', 'Página oficial com os arquivos para PS4, Wii, PS Vita, PS3 e PSP.', 'https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console#download'],
    ['Todos os projetos do criador', 'Perfil oficial de Fuchsia The Jellyfish no itch.io.', 'https://fuchsia-da-jellyfish.itch.io/'],
    ['Todos os devlogs de Bittergiggle', 'Lista de publicações e novidades do projeto para consoles.', 'https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog'],
    ['Bittergiggle para PlayStation Portable', 'Publicação oficial sobre a versão de PSP, lançada em abril de 2026.', 'https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/1490530/bittergiggle-for-the-playstation-portable-launch'],
    ['Atualização do Bittergiggle para PS Vita', 'Publicação oficial sobre melhorias e novidades da versão de PS Vita.', 'https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/978956/bittergiggle-for-the-playstation-vita-update'],
    ['Bluesky do criador', 'Perfil social associado ao perfil oficial do itch.io.', 'https://bsky.app/profile/owlbertwesker.bsky.social'],
    ['X (Twitter) do criador', 'Conta @OwlbertWesker, indicada no perfil e nos devlogs oficiais.', 'https://twitter.com/OwlbertWesker']
  ];

  const HOME_URL = 'https://www.google.com/';

  const audioOriginal = $('audioOriginal');
  const audioReverse = $('audioReverse');
  const artwork = $('artwork');
  const playPauseButton = $('playPauseButton');
  const reverseButton = $('reverseButton');
  const exitFade = $('exitFade');

  // Estado. A pausa manual fica apenas na memória da sessão, como no Android.
  let direction = 'original'; // 'original' | 'reverse'
  let paused = false;
  let waitingForGesture = false;

  let speed = parseFloat(localStorage.getItem('bittergiggle_web_speed') || '1');
  if (!SPEEDS.includes(speed)) speed = 1.00;

  let invertArtworkWithAudio = localStorage.getItem('bittergiggle_web_invert_artwork') !== '0';

  function activeAudio() {
    return direction === 'original' ? audioOriginal : audioReverse;
  }

  function inactiveAudio() {
    return direction === 'original' ? audioReverse : audioOriginal;
  }

  function updatePlayPauseButton() {
    playPauseButton.textContent = paused ? '▶️' : '⏸️';
    playPauseButton.title = paused ? 'Retomar' : 'Pausar';
  }

  function applyArtworkMirror() {
    artwork.classList.toggle('mirrored', direction === 'reverse' && invertArtworkWithAudio);
  }

  function applySpeed() {
    audioOriginal.playbackRate = speed;
    audioReverse.playbackRate = speed;
    buildSpeedMenu();
  }

  function playActive() {
    const current = activeAudio();
    const other = inactiveAudio();
    other.pause();
    other.currentTime = 0;
    current.playbackRate = speed;
    current.play().then(() => {
      paused = false;
      waitingForGesture = false;
      updatePlayPauseButton();
    }).catch(() => {
      paused = true;
      waitingForGesture = true;
      updatePlayPauseButton();
    });
  }

  function pauseActive() {
    activeAudio().pause();
    paused = true;
    updatePlayPauseButton();
  }

  // ⏪ Alterna entre a trilha normal e a invertida. A nova faixa começa
  // imediatamente, mesmo se a anterior estava pausada. Sem mensagens: o
  // indicador visual do botão mostra a direção selecionada.
  reverseButton.addEventListener('click', () => {
    direction = direction === 'original' ? 'reverse' : 'original';
    reverseButton.classList.toggle('active', direction === 'reverse');
    applyArtworkMirror();
    playActive();
  });

  playPauseButton.addEventListener('click', () => {
    if (paused) {
      playActive();
    } else {
      pauseActive();
    }
  });

  // A música inicia novamente ao abrir a página; navegadores podem exigir
  // um toque antes de permitir o áudio, então a primeira interação retoma.
  function tryStartOnLoad() {
    const current = activeAudio();
    current.playbackRate = speed;
    current.play().then(() => {
      paused = false;
      updatePlayPauseButton();
    }).catch(() => {
      paused = true;
      waitingForGesture = true;
      updatePlayPauseButton();
    });
  }

  // Inicie a tentativa assim que o HTML e os elementos de áudio já existem.
  // Esperar pelo evento window.load atrasava a primeira tentativa enquanto
  // outros recursos da página terminavam de carregar.
  tryStartOnLoad();

  function unlockAudioFromFirstInteraction(event) {
    if (!waitingForGesture) return;

    // Os controles de reprodução já cuidam do próprio clique. Pular esses
    // dois evita iniciar no pointerup e pausar logo depois no evento click.
    const target = event.target instanceof Element ? event.target : null;
    if (target && target.closest('#playPauseButton, #reverseButton')) return;

    // O pointerup (toque/clique concluído) é aceito como gesto do usuário em
    // navegadores móveis. Assim qualquer toque na página libera a trilha.
    playActive();
  }

  document.addEventListener('pointerup', unlockAudioFromFirstInteraction, true);
  document.addEventListener('keydown', unlockAudioFromFirstInteraction, true);

  // Ao sair, escurecimento suave de 1,4 s e pausa da faixa ativa.
  $('exitButton').addEventListener('click', () => {
    pauseActive();
    exitFade.classList.add('visible');
    setTimeout(() => openOverlay('exitScreen'), 1450);
  });

  $('reenterButton').addEventListener('click', () => {
    window.location.reload();
  });

  // Sobreposições: apenas uma aberta por vez.
  function openOverlay(id) {
    closeAllOverlays();
    $(id).classList.remove('hidden');
  }

  function closeAllOverlays() {
    document.querySelectorAll('.overlay').forEach((o) => o.classList.add('hidden'));
  }

  document.querySelectorAll('[data-close]').forEach((button) => {
    button.addEventListener('click', () => {
      $(button.getAttribute('data-close')).classList.add('hidden');
    });
  });

  $('speedButton').addEventListener('click', () => { buildSpeedMenu(); openOverlay('speedMenu'); });
  $('photoButton').addEventListener('click', () => openOverlay('photoMenu'));
  $('downloadButton').addEventListener('click', () => openOverlay('downloadMenu'));
  $('linksButton').addEventListener('click', () => openOverlay('linksMenu'));
  $('settingsButton').addEventListener('click', () => { updateSettingsLabel(); openOverlay('settingsOverlay'); });
  $('tutorialButton').addEventListener('click', () => openOverlay('tutorialOverlay'));
  $('browserButton').addEventListener('click', () => {
    openOverlay('browserOverlay');
    if (!browserFrame.getAttribute('src')) {
      browserNavigate(HOME_URL);
    }
  });

  // ⏱️ Menu de velocidade: 0,5× a 2,0×, com preferência salva no navegador.
  function buildSpeedMenu() {
    const container = $('speedOptions');
    container.textContent = '';
    SPEEDS.forEach((value, index) => {
      const row = document.createElement('button');
      row.type = 'button';
      row.className = 'row speed-row' + (value === speed ? ' selected' : '');
      const label = document.createElement('strong');
      label.textContent = SPEED_LABELS[index];
      const check = document.createElement('span');
      check.className = 'check';
      check.textContent = '●';
      row.appendChild(label);
      row.appendChild(check);
      row.addEventListener('click', () => {
        speed = value;
        localStorage.setItem('bittergiggle_web_speed', String(value));
        applySpeed();
      });
      container.appendChild(row);
    });
  }

  // ⚙️ Preferência de inverter a imagem junto com o áudio.
  function updateSettingsLabel() {
    $('settingsArtworkToggle').innerHTML =
      '<strong>Inverter a imagem junto com o áudio (⏪): ' +
      (invertArtworkWithAudio ? 'ATIVADO' : 'DESATIVADO') + '</strong>';
  }

  $('settingsArtworkToggle').addEventListener('click', () => {
    invertArtworkWithAudio = !invertArtworkWithAudio;
    localStorage.setItem('bittergiggle_web_invert_artwork', invertArtworkWithAudio ? '1' : '0');
    applyArtworkMirror();
    updateSettingsLabel();
  });

  // ⬇️ Downloads: arquivos gerados na compilação, salvos na pasta de downloads
  // do navegador. A lista da sessão registra o que foi iniciado agora.
  const sessionDownloads = [];

  function renderSessionDownloads() {
    const list = $('sessionDownloads');
    list.textContent = '';
    if (sessionDownloads.length === 0) {
      const item = document.createElement('li');
      item.textContent = 'Nenhum download iniciado nesta sessão.';
      list.appendChild(item);
      return;
    }
    sessionDownloads.forEach((entry) => {
      const item = document.createElement('li');
      item.textContent = entry.label + ' — iniciado às ' + entry.at;
      list.appendChild(item);
    });
  }

  function triggerDownload(filename, label) {
    const link = document.createElement('a');
    link.href = 'assets/' + filename;
    link.download = filename;
    link.rel = 'noopener';
    document.body.appendChild(link);
    link.click();
    link.remove();
    sessionDownloads.unshift({ label: label, at: new Date().toLocaleTimeString('pt-BR') });
    renderSessionDownloads();
  }

  document.querySelectorAll('[data-download]').forEach((row) => {
    row.addEventListener('click', () => {
      triggerDownload(row.getAttribute('data-download'), row.querySelector('strong').textContent);
    });
  });

  const ART_FILES = {
    original: { file: 'bittergiggle_background.png', label: 'Arte original' },
    negative: { file: 'bittergiggle_background_negative.png', label: 'Arte com as cores invertidas' },
    mirrored: { file: 'bittergiggle_background_mirrored.png', label: 'Arte espelhada horizontalmente' }
  };

  document.querySelectorAll('[data-save-art]').forEach((row) => {
    row.addEventListener('click', () => {
      const choice = ART_FILES[row.getAttribute('data-save-art')];
      triggerDownload(choice.file, choice.label);
    });
  });

  // 🔗 Links do criador, os mesmos do aplicativo Android.
  function buildCreatorLinks() {
    const container = $('creatorLinks');
    container.textContent = '';
    CREATOR_LINKS.forEach((entry) => {
      const link = document.createElement('a');
      link.className = 'link-row';
      link.href = entry[2];
      link.target = '_blank';
      link.rel = 'noopener';
      const title = document.createElement('strong');
      title.textContent = entry[0];
      const description = document.createElement('span');
      description.textContent = entry[1];
      link.appendChild(title);
      link.appendChild(description);
      container.appendChild(link);
    });
  }

  // 🌐 Navegador interno: barra de endereço/pesquisa, voltar, avançar,
  // página inicial do Google, atualizar e abrir em nova aba.
  const browserFrame = $('browserFrame');
  const browserAddress = $('browserAddress');
  let browserHistory = [];
  let browserIndex = -1;

  function normalizeAddress(raw) {
    const value = (raw || '').trim();
    if (!value) return HOME_URL;
    const looksLikeDomain = !value.includes(' ') &&
      /^(https?:\/\/)?([\w-]+\.)+[a-z]{2,}(:\d+)?(\/|\?|#|$)/i.test(value);
    if (looksLikeDomain) {
      return /^https?:\/\//i.test(value) ? value : 'https://' + value;
    }
    return 'https://www.google.com/search?q=' + encodeURIComponent(value);
  }

  function updateBrowserButtons() {
    $('browserBack').disabled = browserIndex <= 0;
    $('browserForward').disabled = browserIndex >= browserHistory.length - 1;
  }

  function browserNavigate(url, options) {
    const push = !options || options.push !== false;
    browserFrame.src = url;
    browserAddress.value = url;
    if (push) {
      browserHistory = browserHistory.slice(0, browserIndex + 1);
      browserHistory.push(url);
      browserIndex = browserHistory.length - 1;
    }
    updateBrowserButtons();
  }

  $('browserForm').addEventListener('submit', (event) => {
    event.preventDefault();
    browserNavigate(normalizeAddress(browserAddress.value));
  });

  $('browserBack').addEventListener('click', () => {
    if (browserIndex > 0) {
      browserIndex -= 1;
      browserNavigate(browserHistory[browserIndex], { push: false });
    }
  });

  $('browserForward').addEventListener('click', () => {
    if (browserIndex < browserHistory.length - 1) {
      browserIndex += 1;
      browserNavigate(browserHistory[browserIndex], { push: false });
    }
  });

  $('browserHome').addEventListener('click', () => browserNavigate(HOME_URL));
  $('browserReload').addEventListener('click', () => {
    if (browserIndex >= 0) {
      browserNavigate(browserHistory[browserIndex], { push: false });
    }
  });

  $('browserOpenTab').addEventListener('click', () => {
    const current = browserIndex >= 0 ? browserHistory[browserIndex] : HOME_URL;
    window.open(current, '_blank', 'noopener');
  });

  // Toque longo (ou clique com o botão direito) na arte abre a prévia com
  // botões grandes SALVAR IMAGEM e CANCELAR, como no aplicativo Android.
  let pressTimer = null;

  function currentDisplayedArt() {
    return (direction === 'reverse' && invertArtworkWithAudio) ? ART_FILES.mirrored : ART_FILES.original;
  }

  function openImagePreview() {
    const choice = currentDisplayedArt();
    $('imagePreviewImg').src = 'assets/' + choice.file;
    openOverlay('imagePreviewOverlay');
  }

  $('saveImageFromPreview').addEventListener('click', () => {
    const choice = currentDisplayedArt();
    triggerDownload(choice.file, choice.label);
    $('imagePreviewOverlay').classList.add('hidden');
  });

  artwork.addEventListener('pointerdown', () => {
    pressTimer = setTimeout(() => {
      pressTimer = null;
      openImagePreview();
    }, 600);
  });

  ['pointerup', 'pointercancel', 'pointerleave'].forEach((eventName) => {
    artwork.addEventListener(eventName, () => {
      if (pressTimer) {
        clearTimeout(pressTimer);
        pressTimer = null;
      }
    });
  });

  artwork.addEventListener('contextmenu', (event) => {
    event.preventDefault();
    openImagePreview();
  });

  // A trilha continua tocando ao navegar pelos recursos da Web; a perda de
  // foco da aba não causa pausa automática.
  if ('mediaSession' in navigator && typeof MediaMetadata !== 'undefined') {
    navigator.mediaSession.metadata = new MediaMetadata({
      title: 'Bittergiggle — Trilha sonora',
      artist: 'Fuchsia The Jellyfish',
      album: 'Bittergiggle Web 1.0.0',
      artwork: [{ src: 'assets/bittergiggle_background.png', sizes: '960x544', type: 'image/png' }]
    });
  }

  buildSpeedMenu();
  buildCreatorLinks();
  renderSessionDownloads();
  applySpeed();
  applyArtworkMirror();
  updatePlayPauseButton();
  reverseButton.classList.toggle('active', direction === 'reverse');
})();
