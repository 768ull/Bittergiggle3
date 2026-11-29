#!/usr/bin/env python3
"""Full desktop edition of Bittergiggle for Windows and Linux."""
from __future__ import annotations

import argparse
import os
import re
import shutil
import sys
from datetime import datetime
from pathlib import Path
from urllib.parse import quote_plus, urlparse

os.environ.setdefault("QT_ENABLE_HIGHDPI_SCALING", "1")
os.environ.setdefault("QTWEBENGINE_CHROMIUM_FLAGS", "--disable-features=MediaRouter")
if hasattr(os, "geteuid") and os.geteuid() == 0:
    os.environ.setdefault("QTWEBENGINE_DISABLE_SANDBOX", "1")

from PySide6.QtCore import QEasingCurve, QEvent, QPropertyAnimation, Qt, QTimer, QUrl, QSettings, QStandardPaths
from PySide6.QtGui import QAction, QDesktopServices, QIcon, QImage, QKeyEvent, QKeySequence, QPixmap, QShortcut
from PySide6.QtMultimedia import QAudioOutput, QMediaPlayer
from PySide6.QtMultimediaWidgets import QVideoWidget
from PySide6.QtWebEngineCore import QWebEngineContextMenuRequest, QWebEngineDownloadRequest, QWebEnginePage, QWebEngineProfile, QWebEngineSettings
from PySide6.QtWebEngineWidgets import QWebEngineView
from PySide6.QtWidgets import (
    QApplication, QComboBox, QDialog, QFileDialog, QFrame, QHBoxLayout, QLabel, QLineEdit,
    QMainWindow, QMenu, QMessageBox, QProgressBar, QPushButton, QScrollArea,
    QSlider, QStackedWidget, QTableWidget, QTableWidgetItem, QVBoxLayout,
    QWidget, QHeaderView, QAbstractItemView,
)

APP_VERSION = "2.1.0"
ARTWORK_SIZE = (960, 544)
SHUTDOWN_SECONDS = 1.4
PLAYBACK_SPEEDS = (0.50, 0.75, 1.00, 1.25, 1.50, 1.75, 2.00)
DOWNLOAD_EXTENSIONS = {
    ".7z", ".apk", ".bin", ".deb", ".dmg", ".exe", ".gz", ".iso", ".msi",
    ".mp3", ".mp4", ".ogg", ".pdf", ".pkg", ".rar", ".rpm", ".tar", ".vpk",
    ".wav", ".webm", ".zip", ".mkv", ".mov", ".png", ".jpg", ".jpeg", ".webp",
}
CREATOR_LINKS = (
    ("Devlog original (versão AMP)", "Publicação em que o criador conta como Bittergiggle chegou ao PS3.", "https://itch.io/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play.amp"),
    ("Devlog original + comentários", "Publicação original com a área de comentários.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play#comments"),
    ("Bittergiggle — página de downloads", "Página oficial com os arquivos para PS4, Wii, PS Vita, PS3 e PSP.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console#download"),
    ("Todos os projetos do criador", "Perfil oficial de Fuchsia The Jellyfish no itch.io.", "https://fuchsia-da-jellyfish.itch.io/"),
    ("Todos os devlogs de Bittergiggle", "Lista de publicações e novidades do projeto para consoles.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog"),
    ("Bittergiggle para PlayStation Portable", "Publicação oficial sobre a versão de PSP.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/1490530/bittergiggle-for-the-playstation-portable-launch"),
    ("Atualização do Bittergiggle para PS Vita", "Publicação oficial sobre melhorias da versão de PS Vita.", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/978956/bittergiggle-for-the-playstation-vita-update"),
    ("Bluesky do criador", "Perfil social associado ao perfil oficial do itch.io.", "https://bsky.app/profile/owlbertwesker.bsky.social"),
    ("X (Twitter) do criador", "Conta @OwlbertWesker.", "https://twitter.com/OwlbertWesker"),
)


def resource_path(name: str) -> Path:
    root = Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent))
    return root / "assets" / name


def app_data_dir() -> Path:
    location = QStandardPaths.writableLocation(QStandardPaths.StandardLocation.AppDataLocation)
    path = Path(location or (Path.home() / ".bittergiggle"))
    path.mkdir(parents=True, exist_ok=True)
    return path


def download_dir(category: str = "BG Download") -> Path:
    base = Path(QStandardPaths.writableLocation(QStandardPaths.StandardLocation.DownloadLocation) or (Path.home() / "Downloads"))
    target = base / category
    target.mkdir(parents=True, exist_ok=True)
    return target


def safe_filename(value: str, fallback: str = "arquivo") -> str:
    name = Path(value or fallback).name.strip()
    name = re.sub(r'[<>:"/\\|?*\x00-\x1f]', "_", name).strip(" .")
    return name or fallback


def unique_path(folder: Path, filename: str) -> Path:
    filename = safe_filename(filename)
    candidate = folder / filename
    if not candidate.exists():
        return candidate
    stem, suffix = candidate.stem, candidate.suffix
    index = 1
    while True:
        alternative = folder / f"{stem} ({index}){suffix}"
        if not alternative.exists():
            return alternative
        index += 1


def display_platform_title() -> str:
    return "Bittergiggle for the Windows" if sys.platform.startswith("win") else "Bittergiggle for the Linux"


def self_test() -> None:
    from PySide6.QtGui import QImage

    artwork = resource_path("Bittergiggle.png")
    original = resource_path("Bittergiggle.ogg")
    reversed_audio = resource_path("Bittergiggle-Reversed.ogg")
    icon = resource_path("Bittergiggle-icon.png")
    inverted_artwork = resource_path("Bittergiggle-Inverted.png")
    original_download = resource_path("Bittergiggle-Cipher.mp3")
    reversed_download = resource_path("Bittergiggle-Cipher-Reversed.mp3")
    videos = (
        resource_path("Bittergiggle-Video-Original.mp4"),
        resource_path("Bittergiggle-Video-Inverted.mp4"),
        resource_path("Bittergiggle-Video-Original-Art-Reversed-Audio.mp4"),
        resource_path("Bittergiggle-Video-Inverted-Art-Original-Audio.mp4"),
    )
    for path in (artwork, inverted_artwork, original, reversed_audio, icon, original_download, reversed_download, *videos):
        if not path.is_file() or path.stat().st_size == 0:
            raise SystemExit(f"FAIL: arquivo obrigatório ausente ou vazio: {path}")
    image = QImage(str(artwork))
    if image.isNull() or (image.width(), image.height()) != ARTWORK_SIZE:
        raise SystemExit(f"FAIL: arte original deve medir 960x544, encontrado {image.width()}x{image.height()}")
    for audio in (original, reversed_audio):
        with audio.open("rb") as stream:
            if stream.read(4) != b"OggS":
                raise SystemExit(f"FAIL: o arquivo não é um fluxo OGG válido: {audio}")
    inverted_image = QImage(str(inverted_artwork))
    if inverted_image.isNull() or (inverted_image.width(), inverted_image.height()) != ARTWORK_SIZE:
        raise SystemExit("FAIL: a arte invertida deve medir 960x544.")
    for tagged_audio in (original_download, reversed_download):
        data = tagged_audio.read_bytes()[:2 * 1024 * 1024]
        if not data.startswith(b"ID3") or b"APIC" not in data:
            raise SystemExit(f"FAIL: MP3 sem capa ID3/APIC incorporada: {tagged_audio}")
    for video in videos:
        with video.open("rb") as stream:
            if stream.read(8)[4:8] != b"ftyp":
                raise SystemExit(f"FAIL: contêiner MP4 inválido: {video}")
    print(
        "PASS: artes normal/espelhada 960x544, ícone, OGG, MP3 com capas "
        "e quatro vídeos MP4 validados."
    )


class BrowserView(QWebEngineView):
    def __init__(self, parent: QWidget | None = None):
        super().__init__(parent)
        self.owner: MainWindow | None = None

    def contextMenuEvent(self, event) -> None:  # noqa: N802 - Qt override
        page = self.page()
        data = page.contextMenuData()
        menu = QMenu(self)
        back = menu.addAction("Voltar")
        back.setEnabled(self.history().canGoBack())
        back.triggered.connect(self.back)
        forward = menu.addAction("Avançar")
        forward.setEnabled(self.history().canGoForward())
        forward.triggered.connect(self.forward)
        menu.addAction("Recarregar", self.reload)

        media_url = data.mediaUrl()
        if media_url.isValid() and not media_url.isEmpty():
            media_type = data.mediaType()
            media_kind = getattr(media_type, "name", str(media_type))
            media_suffix = Path(urlparse(media_url.toString()).path).suffix.lower()
            is_direct_media = media_suffix not in {".m3u8", ".mpd"} and media_url.scheme().lower() in {"http", "https"}
            if media_kind.endswith("MediaTypeImage") or (is_direct_media and media_kind.endswith(("MediaTypeVideo", "MediaTypeAudio"))):
                menu.addSeparator()
                menu.addAction("Salvar imagem / mídia", lambda u=media_url: page.download(u))

        link_url = data.linkUrl()
        if link_url.isValid() and not link_url.isEmpty():
            menu.addSeparator()
            menu.addAction("Abrir link", lambda u=link_url: self.setUrl(u))
            menu.addAction("Copiar endereço do link", lambda u=link_url: QApplication.clipboard().setText(u.toString()))
            suffix = Path(link_url.path()).suffix.lower()
            if suffix in DOWNLOAD_EXTENSIONS:
                menu.addAction("Baixar arquivo", lambda u=link_url: page.download(u))

        selected = data.selectedText().strip()
        if selected:
            menu.addSeparator()
            menu.addAction("Copiar texto selecionado", lambda t=selected: QApplication.clipboard().setText(t))
        menu.exec(event.globalPos())


class DownloadsDialog(QDialog):
    def __init__(self, owner: "MainWindow"):
        super().__init__(owner)
        self.owner = owner
        self.setWindowTitle("Downloads do Bittergiggle")
        self.resize(820, 440)
        layout = QVBoxLayout(self)
        heading = QLabel("DOWNLOADS · Downloads/BG Download")
        heading.setStyleSheet("font-size:16px;font-weight:700;color:#f0f4ef;padding:6px")
        layout.addWidget(heading)
        self.table = QTableWidget(0, 4)
        self.table.setHorizontalHeaderLabels(("Arquivo", "Estado", "Progresso", "Ações"))
        self.table.horizontalHeader().setSectionResizeMode(0, QHeaderView.ResizeMode.Stretch)
        self.table.horizontalHeader().setSectionResizeMode(1, QHeaderView.ResizeMode.ResizeToContents)
        self.table.horizontalHeader().setSectionResizeMode(2, QHeaderView.ResizeMode.ResizeToContents)
        self.table.horizontalHeader().setSectionResizeMode(3, QHeaderView.ResizeMode.ResizeToContents)
        self.table.verticalHeader().setVisible(False)
        self.table.setEditTriggers(QAbstractItemView.EditTrigger.NoEditTriggers)
        self.table.setSelectionBehavior(QAbstractItemView.SelectionBehavior.SelectRows)
        layout.addWidget(self.table)
        footer = QHBoxLayout()
        self.folder_button = QPushButton("Abrir pasta de downloads")
        self.folder_button.clicked.connect(lambda: QDesktopServices.openUrl(QUrl.fromLocalFile(str(download_dir()))))
        footer.addWidget(self.folder_button)
        footer.addStretch(1)
        close = QPushButton("Fechar")
        close.clicked.connect(self.close)
        footer.addWidget(close)
        layout.addLayout(footer)
        self.setStyleSheet("QDialog{background:#111713;color:white} QTableWidget{background:#19221b;color:white;gridline-color:#354339} QHeaderView::section{background:#263329;color:white;padding:7px;border:0} QPushButton{background:#314234;color:white;border:1px solid #566b59;border-radius:7px;padding:7px 10px} QPushButton:hover{background:#405744}")
        self.refresh()

    def refresh(self) -> None:
        entries = self.owner.download_entries
        self.table.setRowCount(len(entries))
        for row, entry in enumerate(entries):
            name = QTableWidgetItem(entry["name"])
            name.setToolTip(str(entry["path"]))
            self.table.setItem(row, 0, name)
            state = entry["state"]
            request = entry.get("request")
            progress = "—"
            if request is not None:
                total = max(0, int(request.totalBytes()))
                received = max(0, int(request.receivedBytes()))
                if total:
                    progress = f"{min(100, int(received * 100 / total))}%"
            self.table.setItem(row, 1, QTableWidgetItem(state))
            self.table.setItem(row, 2, QTableWidgetItem(progress))
            actions = QWidget()
            buttons = QHBoxLayout(actions)
            buttons.setContentsMargins(3, 2, 3, 2)
            if request is not None and state in ("Baixando", "Pausado"):
                if request.isPaused():
                    button = QPushButton("Retomar")
                    button.clicked.connect(lambda checked=False, r=request: r.resume())
                else:
                    button = QPushButton("Pausar")
                    button.clicked.connect(lambda checked=False, r=request: r.pause())
                buttons.addWidget(button)
                cancel = QPushButton("Cancelar")
                cancel.clicked.connect(lambda checked=False, r=request: r.cancel())
                buttons.addWidget(cancel)
            elif state not in ("Baixando", "Pausado"):
                open_button = QPushButton("Abrir")
                open_button.setEnabled(Path(entry["path"]).is_file())
                open_button.clicked.connect(lambda checked=False, e=entry: self.owner.open_download(e))
                buttons.addWidget(open_button)
                copy_path = QPushButton("Copiar caminho")
                copy_path.clicked.connect(lambda checked=False, e=entry: QApplication.clipboard().setText(str(e["path"])))
                buttons.addWidget(copy_path)
                delete = QPushButton("Excluir")
                delete.clicked.connect(lambda checked=False, e=entry: self.owner.delete_download(e))
                buttons.addWidget(delete)
            self.table.setCellWidget(row, 3, actions)


class MediaViewerDialog(QDialog):
    def __init__(self, path: Path, parent: QWidget | None = None):
        super().__init__(parent)
        self.path = path
        self.setWindowTitle(path.name)
        self.resize(900, 620)
        self.setStyleSheet("QDialog{background:#090b09;color:white} QPushButton{background:#263329;color:white;padding:7px 12px;border:1px solid #566b59;border-radius:6px}")
        layout = QVBoxLayout(self)
        suffix = path.suffix.lower()
        if suffix in {".png", ".jpg", ".jpeg", ".webp", ".bmp", ".gif"}:
            image = QLabel()
            image.setAlignment(Qt.AlignmentFlag.AlignCenter)
            pixmap = QPixmap(str(path))
            image.setPixmap(pixmap.scaled(860, 540, Qt.AspectRatioMode.KeepAspectRatio, Qt.TransformationMode.SmoothTransformation))
            layout.addWidget(image, 1)
        elif suffix in {".mp3", ".ogg", ".wav", ".m4a", ".aac", ".flac", ".mp4", ".mkv", ".webm", ".mov"}:
            self.player = QMediaPlayer(self)
            self.audio = QAudioOutput(self)
            self.player.setAudioOutput(self.audio)
            if suffix in {".mp4", ".mkv", ".webm", ".mov"}:
                self.video = QVideoWidget(self)
                self.player.setVideoOutput(self.video)
                layout.addWidget(self.video, 1)
            self.play_button = QPushButton("▶ Reproduzir")
            self.play_button.clicked.connect(self.toggle_play)
            layout.addWidget(self.play_button)
            self.seek = QSlider(Qt.Orientation.Horizontal)
            self.seek.setRange(0, 0)
            self.seek.sliderMoved.connect(self.player.setPosition)
            self.player.positionChanged.connect(self.update_position)
            self.player.durationChanged.connect(lambda d: self.seek.setRange(0, max(0, d)))
            layout.addWidget(self.seek)
            self.player.playbackStateChanged.connect(self.update_play_button)
            self.player.setSource(QUrl.fromLocalFile(str(path)))
            self.player.play()
        else:
            message = QLabel("Este formato não tem pré-visualização interna. Use Abrir para escolher o aplicativo do sistema.")
            message.setWordWrap(True)
            message.setAlignment(Qt.AlignmentFlag.AlignCenter)
            layout.addWidget(message, 1)
            open_button = QPushButton("Abrir com o aplicativo do sistema")
            open_button.clicked.connect(lambda: QDesktopServices.openUrl(QUrl.fromLocalFile(str(path))))
            layout.addWidget(open_button)

        footer = QHBoxLayout()
        footer.addStretch(1)
        close = QPushButton("Fechar")
        close.clicked.connect(self.close)
        footer.addWidget(close)
        layout.addLayout(footer)

    def toggle_play(self) -> None:
        if self.player.playbackState() == QMediaPlayer.PlaybackState.PlayingState:
            self.player.pause()
        else:
            self.player.play()

    def update_play_button(self, state) -> None:
        if hasattr(self, "play_button"):
            playing = state == QMediaPlayer.PlaybackState.PlayingState
            self.play_button.setText("⏸ Pausar" if playing else "▶ Reproduzir")

    def update_position(self, position: int) -> None:
        if not self.seek.isSliderDown():
            self.seek.setValue(position)


class MainWindow(QMainWindow):
    def __init__(self):
        super().__init__()
        self.setWindowTitle(display_platform_title())
        self.setMinimumSize(820, 480)
        self.resize(1160, 720)
        self.setWindowIcon(QIcon(str(resource_path("Bittergiggle-icon.png"))))
        self.settings = QSettings("Bittergiggle", "Desktop")
        self.playback_speed = float(self.settings.value("audio_speed", 1.0))
        if self.playback_speed not in PLAYBACK_SPEEDS:
            self.playback_speed = 1.0
        self.artwork_inverts_with_audio = bool(
            self.settings.value("invert_artwork_with_audio", True, type=bool)
        )
        self.reverse_enabled = False
        self.user_paused = False
        self.shutting_down = False
        self.allow_close = False
        self.close_started_at = 0.0
        self.restore_after_minimize = False
        self.download_entries: list[dict] = []
        self.download_dialog: DownloadsDialog | None = None
        self._download_refresh = QTimer(self)
        self._download_refresh.setInterval(700)
        self._download_refresh.timeout.connect(self.refresh_downloads)
        self._download_refresh.start()

        profile_dir = app_data_dir() / "BrowserProfile"
        profile_dir.mkdir(parents=True, exist_ok=True)
        self.profile = QWebEngineProfile("BittergiggleDesktop", self)
        self.profile.setPersistentStoragePath(str(profile_dir))
        self.profile.setCachePath(str(profile_dir / "Cache"))
        self.original_player, self.original_output = self.make_player(resource_path("Bittergiggle.ogg"))
        self.reversed_player, self.reversed_output = self.make_player(resource_path("Bittergiggle-Reversed.ogg"))
        self.original_player.mediaStatusChanged.connect(lambda status: self.loop_player(self.original_player, status))
        self.reversed_player.mediaStatusChanged.connect(lambda status: self.loop_player(self.reversed_player, status))
        self.enforce_single_audio_source()
        self.active_player().play()

        self.stack = QStackedWidget(self)
        self.setCentralWidget(self.stack)
        self.main_page = self.build_main_page()
        self.browser_page = self.build_browser_page()
        self.stack.addWidget(self.main_page)
        self.stack.addWidget(self.browser_page)
        self.stack.setCurrentWidget(self.main_page)

        self.profile.downloadRequested.connect(self.handle_download_requested)

        self.fade_timer = QTimer(self)
        self.fade_timer.setInterval(30)
        self.fade_timer.timeout.connect(self.update_shutdown_fade)
        self.shortcuts = []
        close_shortcut = QShortcut(QKeySequence(Qt.Key.Key_X), self)
        close_shortcut.activated.connect(self.begin_shutdown)
        self.shortcuts.append(close_shortcut)
        escape_shortcut = QShortcut(QKeySequence(Qt.Key.Key_Escape), self)
        escape_shortcut.activated.connect(self.handle_escape_shortcut)
        self.shortcuts.append(escape_shortcut)


        self.speed_button.setText(f"⏱ {self.playback_speed:g}×")
        self.update_audio_buttons()
        self.apply_playback_speed()
        self.setStyleSheet(self.styleSheet() + "\nQMainWindow{background:#000} QLabel{color:white} QPushButton{background:#263329;color:#f5f7f4;border:1px solid #536653;border-radius:8px;padding:10px 12px;min-height:44px;font-size:14px} QPushButton:hover{background:#3b4d3d} QPushButton:checked{background:#526b54;border:2px solid #a6c5a5} QPushButton:disabled{color:#778078;background:#1a201b}")

    @staticmethod
    def make_player(audio_path: Path):
        output = QAudioOutput()
        output.setVolume(1.0)
        player = QMediaPlayer()
        player.setAudioOutput(output)
        player.setSource(QUrl.fromLocalFile(str(audio_path)))
        return player, output

    def loop_player(self, player: QMediaPlayer, status) -> None:
        if status == QMediaPlayer.MediaStatus.EndOfMedia:
            player.setPosition(0)
            if player is self.active_player() and not self.user_paused and not self.shutting_down:
                player.play()

    def active_player(self) -> QMediaPlayer:
        return self.reversed_player if self.reverse_enabled else self.original_player

    def active_output(self) -> QAudioOutput:
        return self.reversed_output if self.reverse_enabled else self.original_output

    def enforce_single_audio_source(self) -> None:
        """Only the selected soundtrack may be audible or continue playing."""
        inactive_player = self.original_player if self.reverse_enabled else self.reversed_player
        inactive_output = self.original_output if self.reverse_enabled else self.reversed_output
        inactive_player.pause()
        inactive_output.setVolume(0.0)
        self.active_output().setVolume(1.0)

    def build_main_page(self) -> QWidget:
        page = QWidget()
        page.setStyleSheet("background:#000")
        outer = QHBoxLayout(page)
        outer.setContentsMargins(10, 10, 10, 10)
        outer.setSpacing(12)
        self.artwork_label = QLabel()
        self.artwork_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.artwork_label.setMinimumSize(480, 272)
        self.artwork_pixmap = QPixmap(str(resource_path("Bittergiggle.png")))
        if self.artwork_pixmap.isNull():
            self.artwork_label.setText("Não foi possível carregar a arte do Bittergiggle.")
        outer.addWidget(self.artwork_label, 1)

        sidebar_frame = QFrame()
        sidebar_frame.setFixedWidth(190)
        sidebar = QVBoxLayout(sidebar_frame)
        sidebar.setContentsMargins(8, 8, 8, 8)
        sidebar.setSpacing(9)
        self.speed_button = self.make_button("⏱ Velocidade", "speed", self.show_speed_menu)
        sidebar.addWidget(self.speed_button)
        sidebar.addWidget(self.make_button("📷 Salvar imagem ▾", "photo", self.show_artwork_download_menu))
        audio_menu_button = QPushButton("⬇ Baixar mídia ▾")
        audio_menu_button.clicked.connect(self.show_audio_download_menu)
        sidebar.addWidget(audio_menu_button)
        self.pause_button = self.make_button("⏸ Pausar", "pause", self.toggle_pause)
        sidebar.addWidget(self.pause_button)
        self.reverse_button = self.make_button("⏪ Inverter áudio", "reverse", self.toggle_audio_direction)
        self.reverse_button.setCheckable(True)
        sidebar.addWidget(self.reverse_button)
        sidebar.addWidget(self.make_button("🔗 Links do criador", "links", self.show_creator_links))
        sidebar.addWidget(self.make_button("🌐 Navegador", "browser", lambda: self.open_browser("https://www.google.com/")))
        sidebar.addWidget(self.make_button("📘 Tutorial", "tutorial", self.show_tutorial))
        sidebar.addWidget(self.make_button("⚙ Configurações", "settings", self.show_settings_menu))
        sidebar.addStretch(1)
        version = QLabel(f"Bittergiggle Desktop\nVersão {APP_VERSION}")
        version.setStyleSheet("color:#8b9b8d;font-size:11px")
        version.setAlignment(Qt.AlignmentFlag.AlignCenter)
        sidebar.addWidget(version)
        outer.addWidget(sidebar_frame)
        self.update_artwork()
        return page

    def make_button(self, label: str, name: str, callback) -> QPushButton:
        button = QPushButton(label)
        button.setObjectName(name)
        button.setMinimumHeight(48)
        button.clicked.connect(callback)
        return button

    def build_browser_page(self) -> QWidget:
        page = QWidget()
        page.setStyleSheet("background:#080b09")
        layout = QVBoxLayout(page)
        layout.setContentsMargins(8, 8, 8, 8)
        layout.setSpacing(6)
        toolbar = QHBoxLayout()
        for label, title, callback in (
            ("‹", "Voltar", lambda: self.web_view.back()),
            ("›", "Avançar", lambda: self.web_view.forward()),
            ("⌂", "Início", lambda: self.open_browser("https://www.google.com/")),
            ("↻", "Recarregar", lambda: self.web_view.reload()),
        ):
            button = QPushButton(label)
            button.setToolTip(title)
            button.setFixedSize(48, 48)
            button.clicked.connect(callback)
            toolbar.addWidget(button)
        self.address_bar = QLineEdit()
        self.address_bar.setPlaceholderText("Pesquisar ou digitar endereço")
        self.address_bar.setClearButtonEnabled(True)
        self.address_bar.setMinimumHeight(48)
        self.address_bar.returnPressed.connect(self.navigate_address)
        self.address_bar.setStyleSheet("QLineEdit{background:#19231b;color:white;border:1px solid #526653;border-radius:8px;padding:8px;font-size:14px}")
        toolbar.addWidget(self.address_bar, 1)
        go = QPushButton("IR")
        go.setFixedSize(56, 48)
        go.clicked.connect(self.navigate_address)
        toolbar.addWidget(go)
        downloads = QPushButton("⬇ Downloads")
        downloads.clicked.connect(self.show_downloads)
        toolbar.addWidget(downloads)
        back_to_art = QPushButton("✕ Fechar")
        back_to_art.clicked.connect(lambda: self.stack.setCurrentWidget(self.main_page))
        toolbar.addWidget(back_to_art)
        layout.addLayout(toolbar)
        self.web_progress = QProgressBar()
        self.web_progress.setRange(0, 100)
        self.web_progress.setFixedHeight(4)
        self.web_progress.setTextVisible(False)
        self.web_progress.hide()
        layout.addWidget(self.web_progress)

        self.web_view = BrowserView()
        self.web_view.owner = self
        self.web_view.setPage(QWebEnginePage(self.profile, self.web_view))
        web_settings = self.web_view.settings()
        web_settings.setAttribute(QWebEngineSettings.WebAttribute.JavascriptEnabled, True)
        web_settings.setAttribute(QWebEngineSettings.WebAttribute.LocalStorageEnabled, True)
        web_settings.setAttribute(QWebEngineSettings.WebAttribute.FullScreenSupportEnabled, True)
        web_settings.setAttribute(QWebEngineSettings.WebAttribute.JavascriptCanOpenWindows, False)
        web_settings.setAttribute(QWebEngineSettings.WebAttribute.AllowRunningInsecureContent, False)
        self.web_view.loadStarted.connect(lambda: self.web_progress.setValue(0))
        self.web_view.loadProgress.connect(self.update_web_progress)
        self.web_view.loadFinished.connect(self.finish_web_load)
        self.web_view.urlChanged.connect(self.update_address_bar)
        self.web_view.titleChanged.connect(self.update_browser_title)
        self.web_view.page().renderProcessTerminated.connect(self.browser_render_process_terminated)
        layout.addWidget(self.web_view, 1)
        return page

    def show_tutorial(self) -> None:
        QMessageBox.information(
            self,
            "Tutorial do Bittergiggle",
            "🌐 NAVEGADOR\n"
            "Digite um site ou uma pesquisa na barra de endereço e pressione Enter ou IR. "
            "Use ‹ e › para voltar e avançar, ⌂ para abrir o Google e ↻ para atualizar. "
            "As páginas ficam dentro do Bittergiggle.\n\n"
            "⬇ DOWNLOADS\n"
            "Use o botão Downloads na barra superior para acompanhar, pausar, continuar, "
            "cancelar, excluir, abrir ou copiar o caminho dos arquivos. Clique com o botão "
            "direito em imagens, mídias ou links diretos compatíveis para baixar.\n\n"
            "📁 PASTA DE DOWNLOADS\n"
            "Os arquivos baixados pelo navegador ficam em Downloads/BG Download. "
            "A pasta é criada automaticamente quando o primeiro download é iniciado. "
            "Não é preciso escolher uma pasta. As músicas ficam em Downloads/Bittergiggle.\n\n"
            "🎵 MÚSICA\n"
            "⏸ pausa e ▶ retoma. ⏪ alterna entre a faixa original e a invertida. "
            "⏱ altera a velocidade. Somente a faixa selecionada deve tocar.\n"
            "⚙ Em Configurações, escolha se a imagem também deve ficar invertida.\n\n"
            "📷 IMAGEM, VÍDEO E LINKS\n"
            "📷 oferece a imagem original ou espelhada. O botão de download oferece os áudios, "
            "quatro vídeos offline e PERSONALIZAR VÍDEO. Na personalização, escolha "
            "independentemente imagem normal/espelhada e áudio original/reproduzido de trás "
            "para frente. 🔗 abre os links oficiais do criador. "
            "✕ fecha o navegador e volta para a arte."
        )

    def update_artwork(self) -> None:
        if not hasattr(self, "artwork_label") or self.artwork_pixmap.isNull():
            return
        target = self.artwork_label.size()
        if target.width() <= 0 or target.height() <= 0:
            return
        source = self.artwork_pixmap
        if self.reverse_enabled and self.artwork_inverts_with_audio:
            mirrored = source.toImage().mirrored(True, False)
            source = QPixmap.fromImage(mirrored)
        self.artwork_label.setPixmap(source.scaled(
            target, Qt.AspectRatioMode.KeepAspectRatio, Qt.TransformationMode.SmoothTransformation
        ))

    def resizeEvent(self, event) -> None:  # noqa: N802 - Qt override
        super().resizeEvent(event)
        self.update_artwork()

    def show_speed_menu(self) -> None:
        menu = QMenu(self)
        group = []
        for speed in PLAYBACK_SPEEDS:
            action = QAction(f"{speed:g}×", menu)
            action.setCheckable(True)
            action.setChecked(speed == self.playback_speed)
            action.triggered.connect(lambda checked=False, value=speed: self.set_speed(value))
            menu.addAction(action)
            group.append(action)
        menu.exec(self.speed_button.mapToGlobal(self.speed_button.rect().bottomLeft()))

    def set_speed(self, speed: float) -> None:
        if speed not in PLAYBACK_SPEEDS:
            return
        self.playback_speed = speed
        self.settings.setValue("audio_speed", speed)
        self.apply_playback_speed()
        self.speed_button.setText(f"⏱ {speed:g}×")

    def apply_playback_speed(self) -> None:
        self.original_player.setPlaybackRate(self.playback_speed)
        self.reversed_player.setPlaybackRate(self.playback_speed)

    def update_audio_buttons(self) -> None:
        if hasattr(self, "reverse_button"):
            self.reverse_button.setChecked(self.reverse_enabled)
            self.reverse_button.setText("⏪ Áudio invertido" if self.reverse_enabled else "⏪ Áudio original")
        if hasattr(self, "pause_button"):
            self.pause_button.setText("▶ Retomar" if self.user_paused else "⏸ Pausar")

    def toggle_pause(self) -> None:
        if self.user_paused:
            self.user_paused = False
            self.enforce_single_audio_source()
            self.active_player().play()
        else:
            self.user_paused = True
            self.original_player.pause()
            self.reversed_player.pause()
        self.update_audio_buttons()

    def toggle_audio_direction(self) -> None:
        # Direction changes always resume the newly selected track, even if
        # the previous direction was manually paused.
        self.original_player.pause()
        self.reversed_player.pause()
        self.reverse_enabled = not self.reverse_enabled
        self.user_paused = False
        self.apply_playback_speed()
        self.enforce_single_audio_source()
        self.active_player().play()
        self.update_artwork()
        self.update_audio_buttons()

    def show_settings_menu(self) -> None:
        menu = QMenu(self)
        artwork_action = QAction("Inverter a imagem junto com o áudio ⏪", menu)
        artwork_action.setCheckable(True)
        artwork_action.setChecked(self.artwork_inverts_with_audio)
        artwork_action.toggled.connect(self.set_artwork_inversion_enabled)
        menu.addAction(artwork_action)
        menu.exec(self.sender().mapToGlobal(self.sender().rect().bottomLeft()))

    def set_artwork_inversion_enabled(self, enabled: bool) -> None:
        self.artwork_inverts_with_audio = bool(enabled)
        self.settings.setValue("invert_artwork_with_audio", self.artwork_inverts_with_audio)
        self.update_artwork()

    def show_audio_download_menu(self) -> None:
        menu = QMenu(self)
        menu.addAction("⬇ Áudio original", lambda: self.save_audio(False))
        menu.addAction("⏪ Áudio invertido (de trás para frente)", lambda: self.save_audio(True))
        menu.addSeparator()
        menu.addAction("🎬 Vídeo: imagem normal + áudio original", lambda: self.save_video(False, False))
        menu.addAction("🎬 Vídeo: imagem normal + áudio invertido", lambda: self.save_video(False, True))
        menu.addAction("🎬 Vídeo: imagem espelhada + áudio invertido", lambda: self.save_video(True, True))
        menu.addAction("🎬 Vídeo: imagem espelhada + áudio original", lambda: self.save_video(True, False))
        menu.addSeparator()
        menu.addAction("⚙ PERSONALIZAR VÍDEO...", self.show_video_customization_dialog)
        menu.addSeparator()
        menu.addAction(
            "Abrir pasta Downloads/Bittergiggle",
            lambda: QDesktopServices.openUrl(QUrl.fromLocalFile(str(download_dir("Bittergiggle")))),
        )
        menu.exec(self.sender().mapToGlobal(self.sender().rect().bottomLeft()))

    def save_audio(self, reversed_audio: bool) -> None:
        source = resource_path(
            "Bittergiggle-Cipher-Reversed.mp3" if reversed_audio else "Bittergiggle-Cipher.mp3"
        )
        label = "Invertida" if reversed_audio else "Original"
        timestamp = datetime.now().strftime("%Y%m%d-%H%M%S")
        target = unique_path(
            download_dir("Bittergiggle"),
            f"Bittergiggle-Trilha-Sonora-{label}-{timestamp}.mp3",
        )
        try:
            shutil.copyfile(source, target)
            QMessageBox.information(self, "Download concluído", f"Áudio {label.lower()} salvo em:\n{target}")
        except OSError as exc:
            QMessageBox.critical(self, "Falha no download", f"Não foi possível salvar o áudio.\n{exc}")

    def show_video_customization_dialog(self) -> None:
        dialog = QDialog(self)
        dialog.setWindowTitle("Personalizar vídeo")
        dialog.setMinimumWidth(390)
        dialog.setStyleSheet(
            "QDialog{background:#111713;color:white}"
            "QLabel{color:white;font-size:13px}"
            "QComboBox{background:#19231b;color:white;border:1px solid #526653;"
            "border-radius:7px;padding:8px;min-height:30px}"
            "QPushButton{background:#314234;color:white;border:1px solid #566b59;"
            "border-radius:7px;padding:8px 14px;min-height:34px}"
            "QPushButton:hover{background:#405744}"
        )
        layout = QVBoxLayout(dialog)
        layout.setContentsMargins(18, 18, 18, 18)
        layout.setSpacing(10)
        layout.addWidget(QLabel("Escolha separadamente a imagem e o áudio do vídeo:"))

        layout.addWidget(QLabel("POSIÇÃO DA IMAGEM"))
        image_choice = QComboBox(dialog)
        image_choice.addItem("Imagem normal", False)
        image_choice.addItem("Imagem espelhada horizontalmente", True)
        image_choice.setCurrentIndex(1 if self.reverse_enabled and self.artwork_inverts_with_audio else 0)
        layout.addWidget(image_choice)

        layout.addWidget(QLabel("DIREÇÃO DO ÁUDIO"))
        audio_choice = QComboBox(dialog)
        audio_choice.addItem("Áudio original", False)
        audio_choice.addItem("Áudio invertido (de trás para frente)", True)
        audio_choice.setCurrentIndex(1 if self.reverse_enabled else 0)
        layout.addWidget(audio_choice)

        buttons = QHBoxLayout()
        buttons.addStretch(1)
        cancel_button = QPushButton("CANCELAR", dialog)
        cancel_button.clicked.connect(dialog.reject)
        download_button = QPushButton("BAIXAR VÍDEO", dialog)
        download_button.setDefault(True)
        download_button.clicked.connect(dialog.accept)
        buttons.addWidget(cancel_button)
        buttons.addWidget(download_button)
        layout.addLayout(buttons)

        if dialog.exec() == QDialog.DialogCode.Accepted:
            self.save_video(bool(image_choice.currentData()), bool(audio_choice.currentData()))

    def save_video(self, mirrored_artwork: bool, reversed_audio: bool) -> None:
        assets = {
            (False, False): ("Bittergiggle-Video-Original.mp4", "Imagem-Normal-Audio-Original"),
            (False, True): ("Bittergiggle-Video-Original-Art-Reversed-Audio.mp4", "Imagem-Normal-Audio-Invertido"),
            (True, False): ("Bittergiggle-Video-Inverted-Art-Original-Audio.mp4", "Imagem-Espelhada-Audio-Original"),
            (True, True): ("Bittergiggle-Video-Inverted.mp4", "Imagem-Espelhada-Audio-Invertido"),
        }
        asset, label = assets[(bool(mirrored_artwork), bool(reversed_audio))]
        source = resource_path(asset)
        timestamp = datetime.now().strftime("%Y%m%d-%H%M%S")
        target = unique_path(
            download_dir("Bittergiggle"),
            f"Bittergiggle-Video-{label}-{timestamp}.mp4",
        )
        try:
            shutil.copyfile(source, target)
            QMessageBox.information(self, "Vídeo salvo", f"Vídeo salvo em:\n{target}")
        except OSError as exc:
            QMessageBox.critical(self, "Falha no download", f"Não foi possível salvar o vídeo.\n{exc}")

    def show_artwork_download_menu(self) -> None:
        menu = QMenu(self)
        menu.addAction("Salvar imagem original", lambda: self.save_artwork(False))
        menu.addAction("Salvar imagem invertida", lambda: self.save_artwork(True))
        menu.exec(self.sender().mapToGlobal(self.sender().rect().bottomLeft()))

    def save_artwork(self, inverted: bool = False) -> None:
        timestamp = datetime.now().strftime("%Y%m%d-%H%M%S")
        label = "Invertida" if inverted else "Original"
        default = Path(QStandardPaths.writableLocation(QStandardPaths.StandardLocation.PicturesLocation) or str(Path.home())) / "Bittergiggle" / f"Bittergiggle-Imagem-{label}-{timestamp}.png"
        default.parent.mkdir(parents=True, exist_ok=True)
        target, _ = QFileDialog.getSaveFileName(self, f"Salvar imagem {label.lower()}", str(default), "Imagem PNG (*.png)")
        if not target:
            return
        try:
            asset = "Bittergiggle-Inverted.png" if inverted else "Bittergiggle.png"
            shutil.copyfile(resource_path(asset), target)
            QMessageBox.information(self, "Imagem salva", f"Arte {label.lower()} salva em:\n{target}")
        except OSError as exc:
            QMessageBox.critical(self, "Falha ao salvar", str(exc))

    def show_creator_links(self) -> None:
        menu = QMenu(self)
        for title, description, url in CREATOR_LINKS:
            action = QAction(title, menu)
            action.setToolTip(description)
            action.triggered.connect(lambda checked=False, u=url, t=title: self.open_browser(u, t))
            menu.addAction(action)
        menu.exec(self.sender().mapToGlobal(self.sender().rect().bottomLeft()))

    def open_browser(self, url: str, title: str | None = None) -> None:
        self.stack.setCurrentWidget(self.browser_page)
        parsed = urlparse(url)
        if parsed.scheme not in ("http", "https"):
            QMessageBox.warning(self, "Endereço bloqueado", "Somente páginas HTTP e HTTPS podem ser abertas no navegador interno.")
            return
        self.web_view.setUrl(QUrl(url))
        if title:
            self.setWindowTitle(f"{title} — {display_platform_title()}")
        else:
            self.setWindowTitle(display_platform_title())

    def navigate_address(self) -> None:
        text = self.address_bar.text().strip()
        if not text:
            return
        if re.match(r"^https?://", text, re.IGNORECASE):
            target = text
        elif "://" in text:
            QMessageBox.warning(self, "Endereço inválido", "Digite um endereço HTTP/HTTPS ou um termo de pesquisa.")
            return
        elif "." in text and not re.search(r"\s", text):
            target = "https://" + text
        else:
            target = "https://www.google.com/search?q=" + quote_plus(text)
        self.open_browser(target)

    def update_address_bar(self, url: QUrl) -> None:
        if self.stack.currentWidget() == self.browser_page and not self.address_bar.hasFocus():
            self.address_bar.setText(url.toString())

    def update_browser_title(self, title: str) -> None:
        if self.stack.currentWidget() == self.browser_page:
            self.setWindowTitle(f"{title or 'Navegador'} — {display_platform_title()}")

    def update_web_progress(self, value: int) -> None:
        self.web_progress.setValue(value)
        self.web_progress.setVisible(value < 100)

    def finish_web_load(self, ok: bool) -> None:
        self.web_progress.setVisible(False)
        if not ok:
            self.statusBar().showMessage("Não foi possível carregar esta página. Verifique a conexão.", 7000)

    def browser_render_process_terminated(self, status, code: int) -> None:
        QMessageBox.warning(self, "Página encerrada", "O mecanismo de navegação foi reiniciado. Recarregue a página para continuar.")

    def handle_download_requested(self, request: QWebEngineDownloadRequest) -> None:
        suggested = safe_filename(request.downloadFileName(), "download")
        folder = download_dir("BG Download")
        target = unique_path(folder, suggested)
        request.setDownloadDirectory(str(folder))
        request.setDownloadFileName(target.name)
        entry = {"name": target.name, "path": target, "request": request, "state": "Baixando"}
        self.download_entries.append(entry)
        request.stateChanged.connect(lambda *args: self.refresh_downloads())
        request.receivedBytesChanged.connect(lambda *args: self.refresh_downloads())
        request.isFinishedChanged.connect(lambda *args: self.refresh_downloads())
        request.accept()
        self.statusBar().showMessage(f"Download iniciado: {target.name}", 5000)
        self.refresh_downloads()

    def refresh_downloads(self) -> None:
        for entry in self.download_entries:
            request = entry.get("request")
            if request is None:
                continue
            state = request.state()
            state_name = getattr(state, "name", str(state)).lower()
            if "completed" in state_name:
                entry["state"] = "Concluído"
            elif "cancel" in state_name:
                entry["state"] = "Cancelado"
            elif "interrupt" in state_name:
                entry["state"] = "Falhou"
            elif request.isPaused():
                entry["state"] = "Pausado"
            else:
                entry["state"] = "Baixando"
        if self.download_dialog is not None and self.download_dialog.isVisible():
            self.download_dialog.refresh()

    def show_downloads(self) -> None:
        if self.download_dialog is None:
            self.download_dialog = DownloadsDialog(self)
        self.download_dialog.refresh()
        self.download_dialog.show()
        self.download_dialog.raise_()
        self.download_dialog.activateWindow()

    def open_download(self, entry: dict) -> None:
        path = Path(entry["path"])
        if not path.is_file():
            QMessageBox.warning(self, "Arquivo não encontrado", "O arquivo não existe mais no disco.")
            return
        suffix = path.suffix.lower()
        if suffix in {".png", ".jpg", ".jpeg", ".webp", ".bmp", ".gif", ".mp3", ".ogg", ".wav", ".m4a", ".aac", ".flac", ".mp4", ".mkv", ".webm", ".mov"}:
            viewer = MediaViewerDialog(path, self)
            viewer.exec()
        else:
            QDesktopServices.openUrl(QUrl.fromLocalFile(str(path)))

    def delete_download(self, entry: dict) -> None:
        request = entry.get("request")
        if request is not None and entry["state"] in ("Baixando", "Pausado"):
            QMessageBox.information(self, "Download ativo", "Cancele o download antes de excluir o arquivo.")
            return
        path = Path(entry["path"])
        try:
            if path.exists():
                path.unlink()
            if entry in self.download_entries:
                self.download_entries.remove(entry)
            self.refresh_downloads()
        except OSError as exc:
            QMessageBox.critical(self, "Falha ao excluir", str(exc))

    def _keyboard_shortcut_should_yield(self) -> bool:
        focus = QApplication.focusWidget()
        if isinstance(focus, (QLineEdit, QPushButton, QSlider)):
            return True
        return bool(
            focus is not None and self.web_view is not None
            and (focus is self.web_view or self.web_view.isAncestorOf(focus))
        )

    def focus_address_bar(self) -> None:
        self.stack.setCurrentWidget(self.browser_page)
        self.address_bar.setFocus()
        self.address_bar.selectAll()

    def eventFilter(self, watched, event) -> bool:  # noqa: N802 - Qt override
        if isinstance(event, QKeyEvent) and event.type() == QEvent.Type.KeyPress:
            if event.isAutoRepeat():
                return super().eventFilter(watched, event)

            focus = QApplication.focusWidget()
            editing_text = isinstance(focus, QLineEdit)
            browser_focused = bool(
                focus is not None and self.web_view is not None
                and (focus is self.web_view or self.web_view.isAncestorOf(focus))
            )
            control_pressed = bool(event.modifiers() & Qt.KeyboardModifier.ControlModifier)

            if control_pressed and event.key() == Qt.Key.Key_L:
                self.focus_address_bar()
                event.accept()
                return True
            if control_pressed and event.key() == Qt.Key.Key_D:
                self.show_downloads()
                event.accept()
                return True

            if not editing_text and not browser_focused:
                if event.key() == Qt.Key.Key_Space and not isinstance(focus, (QPushButton, QSlider)):
                    self.toggle_pause()
                    event.accept()
                    return True
                if (event.key() == Qt.Key.Key_R
                        and not event.modifiers()
                        and not isinstance(focus, (QPushButton, QSlider))):
                    self.toggle_audio_direction()
                    event.accept()
                    return True

        return super().eventFilter(watched, event)

    def handle_escape_shortcut(self) -> None:
        if self.stack.currentWidget() == self.browser_page:
            if self.web_view.history().canGoBack():
                self.web_view.back()
            else:
                self.stack.setCurrentWidget(self.main_page)
                self.setWindowTitle(display_platform_title())
        else:
            self.begin_shutdown()

    def begin_shutdown(self) -> None:
        if self.shutting_down:
            return
        self.shutting_down = True
        self.close_started_at = 0.0
        self.shutdown_elapsed = 0
        self.initial_volume = self.active_output().volume()
        self.fade_timer.start()

    def update_shutdown_fade(self) -> None:
        self.shutdown_elapsed += self.fade_timer.interval()
        progress = min(1.0, self.shutdown_elapsed / (SHUTDOWN_SECONDS * 1000.0))
        self.setWindowOpacity(max(0.0, 1.0 - progress))
        self.active_output().setVolume(max(0.0, self.initial_volume * (1.0 - progress)))
        if progress >= 1.0:
            self.fade_timer.stop()
            self.original_player.stop()
            self.reversed_player.stop()
            self.allow_close = True
            self.close()

    def changeEvent(self, event) -> None:  # noqa: N802 - Qt override
        super().changeEvent(event)
        if event.type() == QEvent.Type.WindowStateChange and not self.shutting_down:
            if self.isMinimized():
                self.restore_after_minimize = self.active_player().playbackState() == QMediaPlayer.PlaybackState.PlayingState
                if self.restore_after_minimize:
                    self.active_player().pause()
            elif self.restore_after_minimize and not self.user_paused:
                self.enforce_single_audio_source()
                self.active_player().play()
                self.restore_after_minimize = False

    def closeEvent(self, event) -> None:  # noqa: N802 - Qt override
        if not self.allow_close:
            event.ignore()
            self.begin_shutdown()
        else:
            event.accept()


def main() -> int:
    parser = argparse.ArgumentParser(description=display_platform_title())
    parser.add_argument("--self-test", action="store_true", help="validate the packaged media assets")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return 0
    # Qt translates unhandled touch-screen taps into normal widget clicks.
    QApplication.setAttribute(
        Qt.ApplicationAttribute.AA_SynthesizeMouseForUnhandledTouchEvents, True
    )
    app = QApplication(sys.argv[:1])
    app.setApplicationName("Bittergiggle")
    app.setOrganizationName("Bittergiggle")
    app.setApplicationVersion(APP_VERSION)
    app.setWindowIcon(QIcon(str(resource_path("Bittergiggle-icon.png"))))
    window = MainWindow()
    app.installEventFilter(window)
    window.show()
    return app.exec()


if __name__ == "__main__":
    raise SystemExit(main())
