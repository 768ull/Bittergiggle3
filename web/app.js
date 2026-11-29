/* Bittergiggle Web 1.1.3 — PWA instalável com ação de instalação integrada. */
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
  const alignmentFrame = $('alignmentFrame');
  const controlsDock = $('controls');
  const progressButton = $('progressButton');
  const toolsButton = $('toolsButton');
  const screen = $('screen');
  const resourcesToggleButton = $('resourcesToggleButton');

  const ART_FILES = {
    original: { file: 'bittergiggle_background.png', label: 'Arte original — rostos divididos' },
    arms: { file: 'bittergiggle_alt_arms_open.webp', label: 'Bittergiggle — braços abertos' },
    closeup: { file: 'bittergiggle_alt_close_up.webp', label: 'Bittergiggle — close-up, fundo original' },
    closeupBlack: { file: 'bittergiggle_alt_close_up_black.webp', label: 'Bittergiggle — close-up, fundo preto' },
    negative: { file: 'bittergiggle_background_negative.png', label: 'Arte em negativo' },
    mirrored: { file: 'bittergiggle_background_mirrored.png', label: 'Arte espelhada' }
  };

  let artworkVariant = localStorage.getItem('bittergiggle_web_artwork') || 'original';
  if (!Object.prototype.hasOwnProperty.call(ART_FILES, artworkVariant)
      || artworkVariant === 'negative' || artworkVariant === 'mirrored') {
    artworkVariant = 'original';
  }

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

  function syncAlignmentFrame() {
    if (!alignmentFrame || !artwork || !artwork.complete || !artwork.naturalWidth) return;
    const rect = artwork.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    alignmentFrame.style.left = rect.left + 'px';
    alignmentFrame.style.top = rect.top + 'px';
    alignmentFrame.style.width = rect.width + 'px';
    alignmentFrame.style.height = rect.height + 'px';

    // Alinha o dock à borda inferior da arte exibida em retrato e paisagem.
    const bottomInset = Math.max(8, window.innerHeight - rect.bottom + 8);
    controlsDock.style.setProperty('--controls-bottom', bottomInset + 'px');
  }

  function applyArtworkMirror() {
    artwork.classList.toggle('mirrored', direction === 'reverse' && invertArtworkWithAudio);
    requestAnimationFrame(syncAlignmentFrame);
  }

  function selectArtworkVariant(variant) {
    if (!Object.prototype.hasOwnProperty.call(ART_FILES, variant)
        || variant === 'negative' || variant === 'mirrored') return;
    artworkVariant = variant;
    localStorage.setItem('bittergiggle_web_artwork', variant);
    artwork.src = 'assets/' + ART_FILES[variant].file;
    artwork.alt = ART_FILES[variant].label;
    applyArtworkMirror();
    renderArtworkChoices();
  }

  function currentDisplayedArt() {
    return {
      file: ART_FILES[artworkVariant].file,
      label: ART_FILES[artworkVariant].label,
      mirrored: direction === 'reverse' && invertArtworkWithAudio
    };
  }

  function applySpeed() {
    audioOriginal.playbackRate = speed;
    audioReverse.playbackRate = speed;
    buildSpeedMenu();
  }

  artwork.addEventListener('load', syncAlignmentFrame);
  window.addEventListener('resize', syncAlignmentFrame);
  if ('ResizeObserver' in window) {
    new ResizeObserver(syncAlignmentFrame).observe($('screen'));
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

  // Recursos: um único botão abre/fecha a barra horizontal com todos os controles.
  function isPortraitLayout() {
    return window.matchMedia
      ? window.matchMedia('(orientation: portrait)').matches
      : window.innerHeight >= window.innerWidth;
  }

  function setResourcesExpanded(expanded) {
    screen.classList.toggle('resources-open', expanded);
    resourcesToggleButton.setAttribute('aria-expanded', String(expanded));
    resourcesToggleButton.textContent = expanded ? '✕' : '🧰 Recursos';
    resourcesToggleButton.title = expanded ? 'Fechar recursos' : 'Recursos';
    resourcesToggleButton.setAttribute('aria-label', expanded ? 'Fechar recursos' : 'Recursos');
  }

  let lastPortraitLayout = isPortraitLayout();
  setResourcesExpanded(!lastPortraitLayout);

  resourcesToggleButton.addEventListener('click', () => {
    setResourcesExpanded(!screen.classList.contains('resources-open'));
  });

  // Ao girar o aparelho, recolhe a barra em retrato e a abre em paisagem.
  window.addEventListener('resize', () => {
    const portrait = isPortraitLayout();
    if (portrait !== lastPortraitLayout) {
      lastPortraitLayout = portrait;
      setResourcesExpanded(!portrait);
    }
  }, { passive: true });

  // Sobreposições: apenas uma aberta por vez.
  function openOverlay(id) {
    closeAllOverlays();
    $(id).classList.remove('hidden');
    if (id === 'progressOverlay') startProgressRefresh();
  }

  function closeAllOverlays() {
    document.querySelectorAll('.overlay').forEach((o) => o.classList.add('hidden'));
    stopProgressRefresh();
  }

  document.querySelectorAll('[data-close]').forEach((button) => {
    button.addEventListener('click', () => {
      const target = button.getAttribute('data-close');
      $(target).classList.add('hidden');
      if (target === 'progressOverlay') stopProgressRefresh();
    });
  });

  $('speedButton').addEventListener('click', () => { buildSpeedMenu(); openOverlay('speedMenu'); });
  $('photoButton').addEventListener('click', () => openOverlay('photoMenu'));
  $('downloadButton').addEventListener('click', () => openOverlay('downloadMenu'));
  $('linksButton').addEventListener('click', () => openOverlay('linksMenu'));
  $('settingsButton').addEventListener('click', () => { updateSettingsLabel(); openOverlay('settingsOverlay'); });
  $('tutorialButton').addEventListener('click', () => { renderTutorialPage(0); openOverlay('tutorialOverlay'); });
  $('progressButton').addEventListener('click', () => {
    if ($('progressOverlay').classList.contains('hidden')) {
      openOverlay('progressOverlay');
      startProgressRefresh();
    } else {
      $('progressOverlay').classList.add('hidden');
      stopProgressRefresh();
    }
  });
  $('toolsButton').addEventListener('click', () => openOverlay('toolsOverlay'));

  // Instalação PWA: usa o prompt nativo do navegador quando disponível.
  const installWebAppButton = $('installWebAppButton');
  let deferredInstallPrompt = null;

  function isBittergiggleInstalled() {
    return (window.matchMedia && window.matchMedia('(display-mode: standalone)').matches)
      || navigator.standalone === true;
  }

  function updateInstallButton() {
    const installed = isBittergiggleInstalled();
    installWebAppButton.disabled = installed;
    const title = installWebAppButton.querySelector('strong');
    const description = installWebAppButton.querySelector('span');
    title.textContent = installed ? '✓ Web App instalado' : '📲 Instalar Web App';
    description.textContent = installed
      ? 'O Bittergiggle já está instalado neste aparelho.'
      : 'Adicione à tela inicial e abra em uma janela própria, sem a barra do navegador.';
  }

  window.addEventListener('beforeinstallprompt', (event) => {
    event.preventDefault();
    deferredInstallPrompt = event;
    updateInstallButton();
  });

  window.addEventListener('appinstalled', () => {
    deferredInstallPrompt = null;
    updateInstallButton();
  });

  installWebAppButton.addEventListener('click', async () => {
    if (isBittergiggleInstalled()) {
      updateInstallButton();
      return;
    }

    if (!deferredInstallPrompt) {
      window.alert(
        'Para instalar o Bittergiggle Web no Android, abra o menu ⋮ do Chrome e escolha "Instalar app" ou "Adicionar à tela inicial". '
        + 'No iPhone/iPad, use Compartilhar → Adicionar à Tela de Início.'
      );
      return;
    }

    const promptEvent = deferredInstallPrompt;
    deferredInstallPrompt = null;
    await promptEvent.prompt();
    const choice = await promptEvent.userChoice;
    if (choice.outcome !== 'accepted') {
      deferredInstallPrompt = null;
    }
    updateInstallButton();
  });

  updateInstallButton();

  $('openArtworkPicker').addEventListener('click', () => {
    openOverlay('artworkPickerOverlay');
    renderArtworkChoices();
  });
  $('browserButton').addEventListener('click', () => {
    openOverlay('browserOverlay');
    if (!browserFrame.getAttribute('src')) {
      if (browserIndex >= 0 && browserHistory[browserIndex]) {
        browserNavigate(browserHistory[browserIndex], { push: false });
      } else {
        browserNavigate(HOME_URL);
      }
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

  async function exportArtwork(choiceName) {
    let source;
    let mirror = false;
    let addFrame = false;

    if (choiceName === 'current' || choiceName === 'current-framed') {
      source = currentDisplayedArt();
      addFrame = choiceName === 'current-framed';
      mirror = source.mirrored;
    } else if (choiceName === 'current-mirrored') {
      source = currentDisplayedArt();
      mirror = !source.mirrored;
    } else if (choiceName === 'negative') {
      source = ART_FILES.negative;
    } else if (choiceName === 'original') {
      source = ART_FILES.original;
    } else {
      return;
    }

    const image = new Image();
    image.src = 'assets/' + source.file;
    try {
      if (image.decode) await image.decode();
      else await new Promise((resolve, reject) => {
        image.onload = resolve;
        image.onerror = reject;
      });

      const canvas = document.createElement('canvas');
      canvas.width = image.naturalWidth;
      canvas.height = image.naturalHeight;
      const context = canvas.getContext('2d');
      if (!context) throw new Error('Canvas não disponível');

      if (mirror) {
        context.translate(canvas.width, 0);
        context.scale(-1, 1);
      }
      context.drawImage(image, 0, 0);

      if (addFrame) {
        const line = Math.max(4, canvas.width * 0.005);
        context.save();
        context.strokeStyle = '#ff0000';
        context.lineWidth = line;
        context.strokeRect(line / 2, line / 2,
          canvas.width - line, canvas.height - line);
        context.restore();
      }

      const blob = await new Promise((resolve, reject) =>
        canvas.toBlob((value) => value ? resolve(value) : reject(new Error('Falha ao gerar PNG')), 'image/png')
      );
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      const suffix = addFrame ? '-moldura-vermelha' : (mirror ? '-espelhada' : '');
      link.href = url;
      link.download = 'Bittergiggle-' + (source.label || 'Imagem').toLowerCase()
        .replace(/[^a-z0-9]+/g, '-') + suffix + '.png';
      document.body.appendChild(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 30000);
      sessionDownloads.unshift({
        label: source.label + (addFrame ? ' + moldura vermelha' : (mirror ? ' espelhada' : '')),
        at: new Date().toLocaleTimeString('pt-BR')
      });
      renderSessionDownloads();
      $('photoMenu').classList.add('hidden');
    } catch (error) {
      console.error('Não foi possível exportar a arte:', error);
    }
  }

  document.querySelectorAll('[data-save-art]').forEach((row) => {
    row.addEventListener('click', () => exportArtwork(row.getAttribute('data-save-art')));
  });

  function renderArtworkChoices() {
    const container = $('artworkChoices');
    if (!container) return;
    container.textContent = '';
    ['original', 'arms', 'closeup', 'closeupBlack'].forEach((key) => {
      const choice = ART_FILES[key];
      const row = document.createElement('button');
      row.type = 'button';
      row.className = 'row artwork-choice' + (artworkVariant === key ? ' selected' : '');
      const preview = document.createElement('img');
      preview.src = 'assets/' + choice.file;
      preview.alt = '';
      const text = document.createElement('span');
      text.className = 'artwork-choice-label';
      text.textContent = choice.label + (artworkVariant === key ? ' · EM USO' : '');
      row.appendChild(preview);
      row.appendChild(text);
      row.addEventListener('click', () => {
        selectArtworkVariant(key);
        $('artworkPickerOverlay').classList.add('hidden');
        $('toolsOverlay').classList.remove('hidden');
      });
      container.appendChild(row);
    });
  }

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
  try {
    const savedBrowser = JSON.parse(localStorage.getItem('bittergiggle_web_browser_state') || '{}');
    if (Array.isArray(savedBrowser.history)) browserHistory = savedBrowser.history.filter(
      (url) => typeof url === 'string' && /^https:\/\//i.test(url)
    ).slice(-40);
    if (browserHistory.length) {
      browserIndex = Math.max(0, Math.min(browserHistory.length - 1,
        Number.isInteger(savedBrowser.index) ? savedBrowser.index : browserHistory.length - 1));
      browserAddress.value = browserHistory[browserIndex];
    }
  } catch (_) {
    browserHistory = [];
    browserIndex = -1;
  }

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
    try {
      localStorage.setItem('bittergiggle_web_browser_state',
        JSON.stringify({ history: browserHistory.slice(-40), index: browserIndex }));
    } catch (_) { /* armazenamento pode estar indisponível em navegação privada */ }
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

  // A arte principal não abre menus por toque longo ou clique de contexto.
  // Salvar imagem é uma ação exclusiva do botão 📷.

  // A trilha continua tocando ao navegar pelos recursos da Web; a perda de
  // foco da aba não causa pausa automática.
  if ('mediaSession' in navigator && typeof MediaMetadata !== 'undefined') {
    navigator.mediaSession.metadata = new MediaMetadata({
      title: 'Bittergiggle — Trilha sonora',
      artist: 'Fuchsia The Jellyfish',
      album: 'Bittergiggle Web 1.1.0',
      artwork: [{ src: 'assets/bittergiggle_background.png', sizes: '960x544', type: 'image/png' }]
    });
  }

  function formatMediaTime(seconds) {
    if (!Number.isFinite(seconds) || seconds < 0) return '00:00';
    const value = Math.floor(seconds);
    const minutes = Math.floor(value / 60);
    const remaining = value % 60;
    return String(minutes).padStart(2, '0') + ':' + String(remaining).padStart(2, '0');
  }

  let progressTimer = null;
  function updateAudioProgress() {
    const current = activeAudio();
    const duration = Number.isFinite(current.duration) ? current.duration : 0;
    const position = Number.isFinite(current.currentTime) ? current.currentTime : 0;
    const remaining = duration > 0 ? Math.max(0, duration - position) / speed : 0;
    $('progressTrackName').textContent = direction === 'reverse'
      ? 'Áudio invertido · ' + speed.toLocaleString('pt-BR') + '×'
      : 'Áudio original · ' + speed.toLocaleString('pt-BR') + '×';
    $('progressElapsed').textContent = formatMediaTime(position);
    $('progressDuration').textContent = formatMediaTime(duration);
    $('progressRemaining').textContent = 'Repete em ' + formatMediaTime(remaining);
    $('audioProgressFill').style.width = (duration > 0
      ? Math.max(0, Math.min(100, position / duration * 100)) : 0) + '%';
  }

  function startProgressRefresh() {
    stopProgressRefresh();
    updateAudioProgress();
    progressTimer = setInterval(updateAudioProgress, 250);
  }

  function stopProgressRefresh() {
    if (progressTimer) clearInterval(progressTimer);
    progressTimer = null;
  }

  [audioOriginal, audioReverse].forEach((audio) => {
    ['timeupdate', 'durationchange', 'play', 'pause', 'ended', 'ratechange'].forEach((name) =>
      audio.addEventListener(name, updateAudioProgress)
    );
  });

  function renderTutorialPage(index) {
    const pages = [
      {
        title: '🏠 Conhecendo a tela inicial',
        text: 'A tela inicial tem a arte central e os controles laterais. À esquerda ficam links, navegador, tutorial, configurações, progresso da música e Ferramentas. À direita ficam sair, velocidade, salvar imagem, downloads, pausar e inverter áudio.',
        diagram: '<svg viewBox="0 0 440 170" role="img"><defs><marker id="arr0" markerWidth="8" markerHeight="8" refX="6" refY="3" orient="auto"><path d="M0 0 L6 3 L0 6" fill="none" stroke="#8ce59a" stroke-width="1.5"/></marker></defs><rect x="8" y="8" width="424" height="154" rx="12" fill="#050805" stroke="#54745a"/><rect x="120" y="22" width="200" height="126" rx="7" fill="#1d2b20" stroke="#a2b9a7"/><rect x="120" y="22" width="200" height="126" rx="7" fill="none" stroke="red" stroke-width="3"/><g fill="#1e3022" stroke="#a2b9a7"><circle cx="38" cy="31" r="12"/><circle cx="38" cy="59" r="12"/><circle cx="38" cy="87" r="12"/><circle cx="38" cy="115" r="12"/><circle cx="38" cy="143" r="12"/><circle cx="402" cy="31" r="12"/><circle cx="402" cy="59" r="12"/><circle cx="402" cy="87" r="12"/><circle cx="402" cy="115" r="12"/><circle cx="402" cy="143" r="12"/></g><g fill="white" font-size="11" text-anchor="middle"><text x="38" y="35">🌐</text><text x="38" y="63">📘</text><text x="38" y="91">⚙</text><text x="38" y="119">📊</text><text x="38" y="147">🧰</text><text x="402" y="35">✕</text><text x="402" y="63">⏱</text><text x="402" y="91">📷</text><text x="402" y="119">⬇</text><text x="402" y="147">⏸</text></g><path d="M64 86 L116 86" stroke="#8ce59a" stroke-width="2" marker-end="url(#arr0)"/><path d="M376 86 L324 86" stroke="#8ce59a" stroke-width="2" marker-end="url(#arr0)"/></svg>'
      },
      {
        title: '🎵 Música e Media Player',
        text: '⏸️ pausa/retoma. ⏪ alterna entre faixa original e invertida. ⏱️ muda a velocidade entre 0,5× e 2×. 📊 abre o painel em tempo real com tempo decorrido, duração, contagem até repetir e barra de progresso. O tempo restante acompanha a velocidade atual e reinicia no loop.',
        diagram: '<svg viewBox="0 0 440 170"><rect x="10" y="12" width="420" height="146" rx="12" fill="#101710" stroke="#54745a"/><text x="28" y="40" fill="white" font-size="15" font-weight="bold">📊 PROGRESSO DA MÚSICA</text><text x="28" y="69" fill="#dbe9dd" font-size="13">01:24 / 03:40</text><text x="294" y="69" fill="#8ce59a" font-size="12">Repete em 02:16</text><rect x="28" y="84" width="384" height="12" rx="6" fill="#39463c"/><rect x="28" y="84" width="146" height="12" rx="6" fill="#75d48a"/><path d="M195 112 L195 137" stroke="#8ce59a" stroke-width="2"/><path d="M195 137 L190 129 M195 137 L200 129" stroke="#8ce59a" stroke-width="2" fill="none"/><text x="28" y="145" fill="#c5d5c8" font-size="11">Áudio original ou invertido · velocidade aplicada</text></svg>'
      },
      {
        title: '🖼️ Imagens e moldura vermelha',
        text: '🧰 Ferramentas → 🖼️ Trocar imagem permite escolher: rostos divididos (original), braços abertos, close-up com fundo original e close-up com fundo preto. A escolha fica salva no navegador. O botão 📷 oferece salvar a imagem atual, a versão espelhada e a opção “Imagem atual + moldura vermelha”, que grava a borda no próprio PNG. Segurar a foto principal não abre o menu.',
        diagram: '<svg viewBox="0 0 440 170"><rect x="10" y="10" width="420" height="150" rx="12" fill="#101710" stroke="#54745a"/><g><rect x="24" y="32" width="88" height="84" rx="6" fill="#263b2a" stroke="#9ab29e"/><rect x="126" y="32" width="88" height="84" rx="6" fill="#263b2a" stroke="#9ab29e"/><rect x="228" y="32" width="88" height="84" rx="6" fill="#263b2a" stroke="#9ab29e"/><rect x="330" y="32" width="88" height="84" rx="6" fill="#000" stroke="#9ab29e"/><g fill="white" font-size="10" text-anchor="middle"><text x="68" y="130">Original</text><text x="170" y="130">Braços</text><text x="272" y="130">Close-up</text><text x="374" y="130">Fundo preto</text></g></g><rect x="24" y="32" width="88" height="84" rx="6" fill="none" stroke="red" stroke-width="3"/><text x="220" y="151" fill="#ff7777" font-size="10" text-anchor="middle">🟥 Exportar imagem atual + moldura</text></svg>'
      },
      {
        title: '⬇️ Downloads de mídia',
        text: 'O menu disponibiliza os MP3 original e invertido e os quatro MP4 offline: imagem normal/áudio original, imagem espelhada/áudio invertido, imagem normal/áudio invertido e imagem espelhada/áudio original. “Personalizar vídeo” deixa escolher a imagem e o áudio separadamente antes de baixar.',
        diagram: '<svg viewBox="0 0 440 170"><rect x="28" y="12" width="384" height="146" rx="12" fill="#101710" stroke="#54745a"/><text x="48" y="39" fill="white" font-size="14" font-weight="bold">⬇️ DOWNLOADS</text><g fill="#253b29" stroke="#78947e"><rect x="46" y="51" width="348" height="23" rx="5"/><rect x="46" y="80" width="348" height="23" rx="5"/><rect x="46" y="109" width="348" height="35" rx="5"/></g><g fill="white" font-size="11"><text x="58" y="67">🎵 Áudio original / invertido</text><text x="58" y="96">🎬 Quatro combinações de vídeo</text><text x="58" y="124">🎛️ Personalizar vídeo</text><text x="58" y="137" fill="#b9d4be" font-size="9">Escolha arte + direção do áudio</text></g></svg>'
      },
      {
        title: '🧰 Ferramentas',
        text: 'O botão 🧰 abre o espaço reservado às funções extras. No momento, ele contém 🖼️ Trocar imagem. O botão 📊 Media Player continua separado na tela inicial. Novas ferramentas podem ser acrescentadas ao menu sem aumentar a quantidade de controles laterais.',
        diagram: '<svg viewBox="0 0 440 170"><rect x="64" y="16" width="312" height="138" rx="12" fill="#101710" stroke="#54745a"/><text x="88" y="47" fill="white" font-size="16" font-weight="bold">🧰 FERRAMENTAS</text><rect x="88" y="63" width="264" height="46" rx="8" fill="#263b2a" stroke="#8ce59a"/><text x="110" y="91" fill="white" font-size="14">🖼️ Trocar imagem</text><text x="88" y="133" fill="#b9d4be" font-size="11">Novas funções entram aqui.</text></svg>'
      },
      {
        title: '🌐 Navegador e contas',
        text: 'O navegador guarda o último endereço e histórico local. Alguns sites, inclusive o Google, bloqueiam login dentro de quadros incorporados. Quando isso acontecer, use ↗️ para abrir a página no navegador completo do aparelho; ali você pode usar os cookies, a sessão e o gerenciador de senhas do navegador. A página embutida não consegue garantir login automático de sites externos.',
        diagram: '<svg viewBox="0 0 440 170"><rect x="12" y="12" width="416" height="146" rx="10" fill="#101710" stroke="#54745a"/><g fill="#263b2a" stroke="#78947e"><rect x="23" y="24" width="35" height="27" rx="5"/><rect x="63" y="24" width="35" height="27" rx="5"/><rect x="103" y="24" width="35" height="27" rx="5"/><rect x="143" y="24" width="35" height="27" rx="5"/><rect x="183" y="24" width="35" height="27" rx="5"/><rect x="23" y="61" width="394" height="28" rx="7"/><rect x="23" y="98" width="394" height="47" rx="7"/></g><g fill="white" font-size="12" text-anchor="middle"><text x="40" y="43">‹</text><text x="80" y="43">›</text><text x="120" y="43">⌂</text><text x="160" y="43">↻</text><text x="200" y="43">↗</text></g><text x="36" y="80" fill="#dce9df" font-size="11">Endereço ou pesquisa (salvo automaticamente)</text><text x="36" y="126" fill="#dce9df" font-size="12">Página aberta</text></svg>'
      },
      {
        title: '📺 TV, teclado e orientação',
        text: 'Em aparelhos com teclado ou controle, use as setas para mover o foco, OK/Enter para selecionar e Esc/Voltar para retornar. No PWA Android, a barra nativa tem um botão de orientação manual: ele alterna entre retrato e paisagem, sem rotação automática pelo sensor. A disponibilidade do controle remoto Google TV depende da TV e da rede.',
        diagram: '<svg viewBox="0 0 440 170"><rect x="22" y="20" width="396" height="130" rx="10" fill="#101710" stroke="#54745a"/><text x="50" y="48" fill="white" font-size="13" font-weight="bold">CONTROLE</text><g fill="#263b2a" stroke="#8ce59a"><rect x="181" y="36" width="60" height="28" rx="8"/><rect x="146" y="71" width="60" height="28" rx="8"/><rect x="211" y="71" width="60" height="28" rx="8"/><rect x="181" y="106" width="60" height="28" rx="8"/></g><g fill="white" font-size="14" text-anchor="middle"><text x="211" y="55">↑</text><text x="176" y="90">←</text><text x="241" y="90">OK</text><text x="211" y="125">↓</text></g><text x="292" y="81" fill="#b9d4be" font-size="11">↻ Retrato / paisagem</text><path d="M275 84 L288 84" stroke="#8ce59a" stroke-width="2"/></svg>'
      },
      {
        title: '⚙️ Configurações e preferências',
        text: 'A opção “Inverter a imagem junto com o áudio” controla se a arte também será espelhada ao ativar ⏪. A velocidade do áudio e a arte selecionada ficam salvas no armazenamento local deste navegador. Cookies e credenciais de sites externos são controlados pelo navegador e pelos próprios sites; use o gerenciador de senhas do aparelho para preencher logins.',
        diagram: '<svg viewBox="0 0 440 170"><rect x="30" y="18" width="380" height="134" rx="12" fill="#101710" stroke="#54745a"/><text x="52" y="48" fill="white" font-size="15" font-weight="bold">⚙️ CONFIGURAÇÕES</text><rect x="52" y="61" width="336" height="35" rx="7" fill="#263b2a" stroke="#8ce59a"/><text x="67" y="83" fill="white" font-size="12">Imagem junto com ⏪: ATIVADO / DESATIVADO</text><text x="52" y="125" fill="#b9d4be" font-size="11">Velocidade e imagem são salvas localmente.</text></svg>'
      }
    ];
    const safeIndex = Math.max(0, Math.min(pages.length - 1, index));
    const page = pages[safeIndex];
    $('tutorialHeading').textContent = page.title;
    $('tutorialText').textContent = page.text;
    $('tutorialDiagram').innerHTML = page.diagram;
    $('tutorialPageIndicator').textContent = (safeIndex + 1) + ' / ' + pages.length;
    $('tutorialPrevious').disabled = safeIndex === 0;
    $('tutorialNext').disabled = safeIndex === pages.length - 1;
    $('tutorialTabs').querySelectorAll('[data-tutorial-page]').forEach((button) => {
      button.classList.toggle('selected', Number(button.dataset.tutorialPage) === safeIndex);
    });
    $('tutorialPrevious').onclick = () => renderTutorialPage(safeIndex - 1);
    $('tutorialNext').onclick = () => renderTutorialPage(safeIndex + 1);
  }

  $('tutorialTabs').querySelectorAll('[data-tutorial-page]').forEach((button) => {
    button.addEventListener('click', () => renderTutorialPage(Number(button.dataset.tutorialPage)));
  });

  // Combinações dos quatro vídeos offline, iguais ao Android.
  $('downloadCustomVideo').addEventListener('click', () => {
    const artworkChoice = $('videoArtworkChoice').value;
    const audioChoice = $('videoAudioChoice').value;
    const files = {
      'normal-original': 'bittergiggle_video_original.mp4',
      'mirrored-reversed': 'bittergiggle_video_reversed.mp4',
      'normal-reversed': 'bittergiggle_video_original_art_reversed_audio.mp4',
      'mirrored-original': 'bittergiggle_video_inverted_art_original_audio.mp4'
    };
    const key = artworkChoice + '-' + audioChoice;
    const file = files[key];
    if (file) triggerDownload(file, 'Vídeo personalizado — imagem '
      + (artworkChoice === 'mirrored' ? 'espelhada' : 'normal') + ', áudio '
      + (audioChoice === 'reversed' ? 'invertido' : 'original'));
  });

  function updateCustomVideoDescription() {
    $('customVideoDescription').textContent =
      ( $('videoArtworkChoice').value === 'mirrored' ? 'Imagem espelhada' : 'Imagem normal' )
      + ' + áudio ' + ($('videoAudioChoice').value === 'reversed' ? 'invertido' : 'original') + '.';
  }
  $('videoArtworkChoice').addEventListener('change', updateCustomVideoDescription);
  $('videoAudioChoice').addEventListener('change', updateCustomVideoDescription);

  // A trilha continua tocando ao navegar pelos recursos da Web; a perda de
  // foco da aba não causa pausa automática.
  if ('mediaSession' in navigator && typeof MediaMetadata !== 'undefined') {
    navigator.mediaSession.metadata = new MediaMetadata({
      title: 'Bittergiggle — Trilha sonora',
      artist: 'Fuchsia The Jellyfish',
      album: 'Bittergiggle Web 1.1.0',
      artwork: [{ src: 'assets/bittergiggle_background.png', sizes: '960x544', type: 'image/png' }]
    });
  }

  buildSpeedMenu();
  buildCreatorLinks();
  renderSessionDownloads();
  applySpeed();
  selectArtworkVariant(artworkVariant);
  renderTutorialPage(0);
  renderArtworkChoices();
  updateCustomVideoDescription();
  applyArtworkMirror();
  updatePlayPauseButton();
  reverseButton.classList.toggle('active', direction === 'reverse');
})();
