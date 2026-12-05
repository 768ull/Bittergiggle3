using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Threading.Tasks;
using Windows.ApplicationModel;
using Windows.Foundation;
using Windows.Media.Core;
using Windows.Media.Playback;
using Windows.Networking.BackgroundTransfer;
using Windows.Storage;
using Windows.Storage.Pickers;
using Windows.System;
using Windows.UI.Core;
using Windows.UI.Xaml;
using Windows.UI.Xaml.Controls;
using Windows.UI.Xaml.Input;
using Windows.UI.Xaml.Media.Imaging;
using Windows.Web;

namespace BittergiggleXbox
{
    public sealed partial class MainPage : Page
    {
        private MediaPlayer _musicPlayer;
        private MediaPlayer _viewerPlayer;
        private bool _reverseAudio;
        private bool _userPaused;
        private bool _invertArtworkWithAudio = true;
        private double _playbackSpeed = 1.0;
        private bool _loaded;
        private readonly List<StorageFile> _downloadedFiles = new List<StorageFile>();
        private readonly List<DownloadOperation> _activeDownloads = new List<DownloadOperation>();
        private readonly Dictionary<DownloadOperation, IAsyncOperationWithProgress<DownloadOperation, DownloadOperation>> _downloadStarts =
            new Dictionary<DownloadOperation, IAsyncOperationWithProgress<DownloadOperation, DownloadOperation>>();

        private static readonly string[] BrowserDownloadExtensions =
        {
            ".mp4", ".m4v", ".mkv", ".webm", ".mov", ".mp3", ".m4a", ".ogg",
            ".wav", ".png", ".jpg", ".jpeg", ".webp", ".gif", ".pdf", ".zip",
            ".7z", ".rar", ".apk", ".exe", ".msi", ".deb", ".vpk", ".pkg"
        };

        public MainPage()
        {
            InitializeComponent();
            Browser.Settings.IsJavaScriptEnabled = true;
            Browser.Settings.IsIndexedDBEnabled = true;
            ViewerPlayerElement.SetMediaPlayer(_viewerPlayer = new MediaPlayer());
            _musicPlayer = new MediaPlayer();
            _musicPlayer.IsLoopingEnabled = true;
            Window.Current.CoreWindow.KeyDown += CoreWindow_KeyDown;
        }

        private async void MainPage_Loaded(object sender, RoutedEventArgs e)
        {
            if (_loaded) return;
            _loaded = true;

            object savedInvert = ApplicationData.Current.LocalSettings.Values["invertArtworkWithAudio"];
            if (savedInvert is bool) _invertArtworkWithAudio = (bool)savedInvert;

            object savedSpeed = ApplicationData.Current.LocalSettings.Values["playbackSpeed"];
            if (savedSpeed is double) _playbackSpeed = (double)savedSpeed;

            await SetAudioDirectionAsync(false, true);
            SetStatus("Pronto • Controle A seleciona, B volta e o direcional navega.");
            FocusFirstMainButton();
        }

        private void MainPage_Unloaded(object sender, RoutedEventArgs e)
        {
            Window.Current.CoreWindow.KeyDown -= CoreWindow_KeyDown;
            if (_musicPlayer != null)
            {
                _musicPlayer.Pause();
                _musicPlayer.Dispose();
                _musicPlayer = null;
            }
            if (_viewerPlayer != null)
            {
                _viewerPlayer.Pause();
                _viewerPlayer.Dispose();
                _viewerPlayer = null;
            }
        }

        private void FocusFirstMainButton()
        {
            if (PauseButton != null) PauseButton.Focus(FocusState.Programmatic);
        }

        private async Task SetAudioDirectionAsync(bool reversed, bool startIfNotPaused)
        {
            _reverseAudio = reversed;
            string asset = reversed ? "Bittergiggle-Reversed.ogg" : "Bittergiggle.ogg";
            StorageFile audio = await Package.Current.InstalledLocation.GetFileAsync("Assets/" + asset);
            _musicPlayer.Source = MediaSource.CreateFromStorageFile(audio);
            _musicPlayer.IsLoopingEnabled = true;
            _musicPlayer.PlaybackSession.PlaybackRate = _playbackSpeed;

            if (startIfNotPaused && !_userPaused)
                _musicPlayer.Play();
            else
                _musicPlayer.Pause();

            UpdateArtwork();
            SetStatus(reversed ? "Áudio invertido • reprodução de trás para frente" : "Áudio original");
        }

        private void UpdateArtwork()
        {
            string asset = (_reverseAudio && _invertArtworkWithAudio)
                ? "Bittergiggle-Inverted.png"
                : "Bittergiggle.png";
            ArtworkImage.Source = new BitmapImage(new Uri("ms-appx:///Assets/" + asset));
        }

        private void SetStatus(string message)
        {
            if (StatusText != null) StatusText.Text = message;
        }

        private void PauseButton_Click(object sender, RoutedEventArgs e)
        {
            if (_userPaused)
            {
                _userPaused = false;
                _musicPlayer.Play();
                PauseButton.Content = "⏸  PAUSAR MÚSICA";
                SetStatus("Música retomada");
            }
            else
            {
                _userPaused = true;
                _musicPlayer.Pause();
                PauseButton.Content = "▶  RETOMAR MÚSICA";
                SetStatus("Música pausada");
            }
        }

        private async void ReverseButton_Click(object sender, RoutedEventArgs e)
        {
            await SetAudioDirectionAsync(!_reverseAudio, true);
        }

        private async void SpeedButton_Click(object sender, RoutedEventArgs e)
        {
            await ShowSettingsAsync();
        }

        private async void PhotoButton_Click(object sender, RoutedEventArgs e)
        {
            await ShowPhotoMenuAsync();
        }

        private async void DownloadButton_Click(object sender, RoutedEventArgs e)
        {
            await ShowMediaMenuAsync();
        }

        private async void DownloadsButton_Click(object sender, RoutedEventArgs e)
        {
            await ShowDownloadsAsync();
        }

        private async void CreatorLinksButton_Click(object sender, RoutedEventArgs e)
        {
            await ShowCreatorLinksAsync();
        }

        private void BrowserButton_Click(object sender, RoutedEventArgs e)
        {
            OpenBrowser(new Uri("https://www.google.com/"));
        }

        private async void TutorialButton_Click(object sender, RoutedEventArgs e)
        {
            await ShowInfoAsync(
                "TUTORIAL DO BITTERGIGGLE",
                "CONTROLE XBOX\\n" +
                "Use o direcional ou o analógico esquerdo para navegar. A seleciona. B volta ou fecha a tela atual.\\n\\n" +
                "MÚSICA\\n" +
                "⏸ pausa e retoma. ⏪ alterna entre áudio original e reproduzido de trás para frente. ⏱ altera a velocidade de 0,5× a 2×.\\n\\n" +
                "VÍDEOS\\n" +
                "⬇ oferece quatro vídeos offline e PERSONALIZAR VÍDEO. Escolha imagem normal/espelhada e áudio original/invertido separadamente.\\n\\n" +
                "NAVEGADOR\\n" +
                "🌐 abre páginas dentro do Bittergiggle. Links diretos de arquivos compatíveis podem ser baixados pelo gerenciador do Xbox. Transmissões protegidas e playlists HLS/DASH não são convertidas em arquivos.\\n\\n" +
                "ARQUIVOS\\n" +
                "O seletor do Xbox permite escolher onde salvar vídeos, áudios e imagens. A tela DOWNLOADS mostra os itens salvos nesta sessão e as transferências em andamento."
            );
        }

        private async void SettingsButton_Click(object sender, RoutedEventArgs e)
        {
            await ShowSettingsAsync();
        }

        private async Task ShowPhotoMenuAsync()
        {
            var panel = new StackPanel();
            var dialog = CreateDialog("SALVAR IMAGEM", panel, "FECHAR");

            AddDialogAction(dialog, panel, "SALVAR IMAGEM ORIGINAL",
                async () => await SaveBundledAssetAsync("Bittergiggle.png", ".png", "Imagem-Bittergiggle"));
            AddDialogAction(dialog, panel, "SALVAR IMAGEM ESPELHADA",
                async () => await SaveBundledAssetAsync("Bittergiggle-Inverted.png", ".png", "Imagem-Bittergiggle-Espelhada"));

            await dialog.ShowAsync();
        }

        private async Task ShowMediaMenuAsync()
        {
            var panel = new StackPanel();
            var dialog = CreateDialog("BAIXAR MÍDIA", panel, "FECHAR");

            AddDialogAction(dialog, panel, "ÁUDIO ORIGINAL (MP3)",
                async () => await SaveBundledAssetAsync("Bittergiggle-Cipher.mp3", ".mp3", "Bittergiggle-Trilha-Sonora-Original"));
            AddDialogAction(dialog, panel, "ÁUDIO INVERTIDO (MP3)",
                async () => await SaveBundledAssetAsync("Bittergiggle-Cipher-Reversed.mp3", ".mp3", "Bittergiggle-Trilha-Sonora-Invertida"));
            AddDialogAction(dialog, panel, "VÍDEO: IMAGEM NORMAL + ÁUDIO ORIGINAL",
                async () => await SaveVideoAsync(false, false));
            AddDialogAction(dialog, panel, "VÍDEO: IMAGEM NORMAL + ÁUDIO INVERTIDO",
                async () => await SaveVideoAsync(false, true));
            AddDialogAction(dialog, panel, "VÍDEO: IMAGEM ESPELHADA + ÁUDIO ORIGINAL",
                async () => await SaveVideoAsync(true, false));
            AddDialogAction(dialog, panel, "VÍDEO: IMAGEM ESPELHADA + ÁUDIO INVERTIDO",
                async () => await SaveVideoAsync(true, true));
            AddDialogAction(dialog, panel, "⚙ PERSONALIZAR VÍDEO...",
                async () => await ShowVideoCustomizationAsync());

            await dialog.ShowAsync();
        }

        private async Task ShowVideoCustomizationAsync()
        {
            var imageChoice = new ComboBox
            {
                MinWidth = 420,
                FontSize = 20,
                HorizontalAlignment = HorizontalAlignment.Stretch
            };
            imageChoice.Items.Add(new ComboBoxItem { Content = "Imagem normal", Tag = false });
            imageChoice.Items.Add(new ComboBoxItem { Content = "Imagem espelhada horizontalmente", Tag = true });
            imageChoice.SelectedIndex = (_reverseAudio && _invertArtworkWithAudio) ? 1 : 0;

            var audioChoice = new ComboBox
            {
                MinWidth = 420,
                FontSize = 20,
                HorizontalAlignment = HorizontalAlignment.Stretch
            };
            audioChoice.Items.Add(new ComboBoxItem { Content = "Áudio original", Tag = false });
            audioChoice.Items.Add(new ComboBoxItem { Content = "Áudio invertido (de trás para frente)", Tag = true });
            audioChoice.SelectedIndex = _reverseAudio ? 1 : 0;

            var panel = new StackPanel();
            panel.Children.Add(new TextBlock
            {
                Text = "POSIÇÃO DA IMAGEM",
                FontSize = 18,
                Margin = new Thickness(0, 0, 0, 8)
            });
            panel.Children.Add(imageChoice);
            panel.Children.Add(new TextBlock
            {
                Text = "DIREÇÃO DO ÁUDIO",
                FontSize = 18,
                Margin = new Thickness(0, 18, 0, 8)
            });
            panel.Children.Add(audioChoice);

            var dialog = CreateDialog("PERSONALIZAR VÍDEO", panel, "CANCELAR");
            dialog.PrimaryButtonText = "BAIXAR VÍDEO";
            dialog.DefaultButton = ContentDialogButton.Primary;
            dialog.PrimaryButtonClick += async (s, args) =>
            {
                var deferral = args.GetDeferral();
                try
                {
                    bool mirrored = (bool)((ComboBoxItem)imageChoice.SelectedItem).Tag;
                    bool reversed = (bool)((ComboBoxItem)audioChoice.SelectedItem).Tag;
                    await SaveVideoAsync(mirrored, reversed);
                }
                finally
                {
                    deferral.Complete();
                }
            };
            await dialog.ShowAsync();
        }

        private async Task SaveVideoAsync(bool mirroredArtwork, bool reversedAudio)
        {
            string asset;
            string name;
            if (!mirroredArtwork && !reversedAudio)
            {
                asset = "Bittergiggle-Video-Original.mp4";
                name = "Bittergiggle-Imagem-Normal-Audio-Original";
            }
            else if (!mirroredArtwork && reversedAudio)
            {
                asset = "Bittergiggle-Video-Original-Art-Reversed-Audio.mp4";
                name = "Bittergiggle-Imagem-Normal-Audio-Invertido";
            }
            else if (mirroredArtwork && !reversedAudio)
            {
                asset = "Bittergiggle-Video-Inverted-Art-Original-Audio.mp4";
                name = "Bittergiggle-Imagem-Espelhada-Audio-Original";
            }
            else
            {
                asset = "Bittergiggle-Video-Inverted.mp4";
                name = "Bittergiggle-Imagem-Espelhada-Audio-Invertido";
            }

            await SaveBundledAssetAsync(asset, ".mp4", name);
        }

        private async Task SaveBundledAssetAsync(string assetName, string extension, string suggestedName)
        {
            try
            {
                var picker = new FileSavePicker();
                picker.SuggestedStartLocation = PickerLocationId.Downloads;
                picker.SuggestedFileName = suggestedName;
                picker.FileTypeChoices.Add("Arquivo " + extension.ToUpperInvariant(), new List<string> { extension });

                StorageFile destination = await picker.PickSaveFileAsync();
                if (destination == null)
                {
                    SetStatus("Salvamento cancelado");
                    return;
                }

                StorageFile source = await Package.Current.InstalledLocation.GetFileAsync("Assets/" + assetName);
                await source.CopyAndReplaceAsync(destination);
                RememberDownload(destination);
                SetStatus("Arquivo salvo: " + destination.Name);
            }
            catch (Exception ex)
            {
                await ShowInfoAsync("NÃO FOI POSSÍVEL SALVAR", ex.Message);
            }
        }

        private async Task ShowSettingsAsync()
        {
            var panel = new StackPanel();
            var invertCheck = new CheckBox
            {
                Content = "Espelhar a imagem junto com o áudio invertido",
                IsChecked = _invertArtworkWithAudio,
                FontSize = 19,
                Margin = new Thickness(0, 0, 0, 18)
            };
            panel.Children.Add(invertCheck);
            panel.Children.Add(new TextBlock
            {
                Text = "VELOCIDADE DA MÚSICA",
                FontSize = 18,
                Margin = new Thickness(0, 0, 0, 8)
            });

            var speedChoice = new ComboBox
            {
                MinWidth = 260,
                FontSize = 20
            };
            double[] speeds = { 0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0 };
            foreach (double speed in speeds)
                speedChoice.Items.Add(new ComboBoxItem { Content = speed.ToString("0.##") + "×", Tag = speed });
            speedChoice.SelectedIndex = Array.IndexOf(speeds, _playbackSpeed);
            if (speedChoice.SelectedIndex < 0) speedChoice.SelectedIndex = 2;
            panel.Children.Add(speedChoice);

            var dialog = CreateDialog("CONFIGURAÇÕES", panel, "CANCELAR");
            dialog.PrimaryButtonText = "SALVAR";
            dialog.DefaultButton = ContentDialogButton.Primary;
            dialog.PrimaryButtonClick += (s, args) =>
            {
                _invertArtworkWithAudio = invertCheck.IsChecked == true;
                _playbackSpeed = (double)((ComboBoxItem)speedChoice.SelectedItem).Tag;
                ApplicationData.Current.LocalSettings.Values["invertArtworkWithAudio"] = _invertArtworkWithAudio;
                ApplicationData.Current.LocalSettings.Values["playbackSpeed"] = _playbackSpeed;
                _musicPlayer.PlaybackSession.PlaybackRate = _playbackSpeed;
                UpdateArtwork();
                SetStatus("Configurações salvas");
            };
            await dialog.ShowAsync();
        }

        private ContentDialog CreateDialog(string title, UIElement content, string closeText)
        {
            return new ContentDialog
            {
                Title = title,
                Content = content,
                CloseButtonText = closeText,
                DefaultButton = ContentDialogButton.Close,
                RequestedTheme = ElementTheme.Dark
            };
        }

        private void AddDialogAction(ContentDialog dialog, Panel panel, string label, Func<Task> action)
        {
            var button = new Button
            {
                Content = label,
                Style = (Style)Application.Current.Resources["ConsoleButtonStyle"],
                HorizontalAlignment = HorizontalAlignment.Stretch,
                Margin = new Thickness(0, 0, 0, 8)
            };
            button.Click += async (s, e) =>
            {
                dialog.Hide();
                await action();
            };
            panel.Children.Add(button);
        }

        private async Task ShowCreatorLinksAsync()
        {
            var panel = new StackPanel();
            var dialog = CreateDialog("LINKS OFICIAIS DO CRIADOR", panel, "FECHAR");
            AddLinkAction(dialog, panel, "Devlog original", "https://itch.io/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play.amp");
            AddLinkAction(dialog, panel, "Página oficial de Bittergiggle", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console#download");
            AddLinkAction(dialog, panel, "Projetos do criador", "https://fuchsia-da-jellyfish.itch.io/");
            AddLinkAction(dialog, panel, "Todos os devlogs", "https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog");
            AddLinkAction(dialog, panel, "Bluesky do criador", "https://bsky.app/profile/owlbertwesker.bsky.social");
            AddLinkAction(dialog, panel, "X / Twitter do criador", "https://twitter.com/OwlbertWesker");
            await dialog.ShowAsync();
        }

        private void AddLinkAction(ContentDialog dialog, Panel panel, string label, string url)
        {
            AddDialogAction(dialog, panel, label, async () =>
            {
                OpenBrowser(new Uri(url));
                await Task.CompletedTask;
            });
        }

        private async Task ShowDownloadsAsync()
        {
            var panel = new StackPanel();
            var scroll = new ScrollViewer
            {
                Content = panel,
                MaxHeight = 560,
                VerticalScrollBarVisibility = ScrollBarVisibility.Auto
            };
            var dialog = CreateDialog("DOWNLOADS", scroll, "FECHAR");

            if (_activeDownloads.Count == 0 && _downloadedFiles.Count == 0)
            {
                panel.Children.Add(new TextBlock
                {
                    Text = "Nenhum download nesta sessão.",
                    FontSize = 20,
                    Margin = new Thickness(0, 12, 0, 12)
                });
            }

            foreach (DownloadOperation operation in _activeDownloads.ToList())
            {
                var row = new StackPanel { Margin = new Thickness(0, 0, 0, 14) };
                row.Children.Add(new TextBlock
                {
                    Text = operation.ResultFile != null ? operation.ResultFile.Name : operation.Guid.ToString(),
                    FontSize = 17
                });
                row.Children.Add(new TextBlock
                {
                    Text = operation.Progress.Status + " • " +
                           operation.Progress.BytesReceived.ToString("N0") + " bytes",
                    FontSize = 14,
                    Foreground = new Windows.UI.Xaml.Media.SolidColorBrush(Windows.UI.Colors.LightGray)
                });
                var controls = new StackPanel { Orientation = Orientation.Horizontal };
                var pause = new Button { Content = "PAUSAR / RETOMAR", Margin = new Thickness(0, 4, 8, 0) };
                pause.Click += (s, e) =>
                {
                    if (operation.Progress.Status == BackgroundTransferStatus.Running)
                        operation.Pause();
                    else if (operation.Progress.Status == BackgroundTransferStatus.PausedByApplication)
                        operation.Resume();
                    SetStatus("Estado do download: " + operation.Progress.Status);
                };
                var cancel = new Button { Content = "CANCELAR", Margin = new Thickness(0, 4, 8, 0) };
                cancel.Click += (s, e) =>
                {
                    IAsyncOperationWithProgress<DownloadOperation, DownloadOperation> startOperation;
                    if (_downloadStarts.TryGetValue(operation, out startOperation))
                    {
                        // Cancel the WinRT async operation; DownloadOperation itself has no Cancel() method.
                        startOperation.Cancel();
                        SetStatus("Cancelamento solicitado");
                    }
                };
                controls.Children.Add(pause);
                controls.Children.Add(cancel);
                row.Children.Add(controls);
                panel.Children.Add(row);
            }

            foreach (StorageFile file in _downloadedFiles.ToList())
            {
                var row = new StackPanel { Margin = new Thickness(0, 0, 0, 14) };
                row.Children.Add(new TextBlock { Text = file.Name, FontSize = 17 });
                var controls = new StackPanel { Orientation = Orientation.Horizontal };
                var open = new Button { Content = "ABRIR", Margin = new Thickness(0, 4, 8, 0) };
                open.Click += async (s, e) =>
                {
                    dialog.Hide();
                    await OpenDownloadedFileAsync(file);
                };
                var delete = new Button { Content = "EXCLUIR", Margin = new Thickness(0, 4, 8, 0) };
                delete.Click += async (s, e) =>
                {
                    await file.DeleteAsync();
                    _downloadedFiles.Remove(file);
                    SetStatus("Arquivo excluído: " + file.Name);
                    dialog.Hide();
                    await ShowDownloadsAsync();
                };
                controls.Children.Add(open);
                controls.Children.Add(delete);
                row.Children.Add(controls);
                panel.Children.Add(row);
            }

            await dialog.ShowAsync();
        }

        private void RememberDownload(StorageFile file)
        {
            if (!_downloadedFiles.Any(item => item.Path == file.Path))
                _downloadedFiles.Add(file);
        }

        private async Task OpenDownloadedFileAsync(StorageFile file)
        {
            string extension = Path.GetExtension(file.Name).ToLowerInvariant();
            ViewerPanel.Visibility = Visibility.Visible;
            HomePanel.Visibility = Visibility.Collapsed;
            BrowserPanel.Visibility = Visibility.Collapsed;
            ViewerTitle.Text = file.Name;

            if (extension == ".png" || extension == ".jpg" || extension == ".jpeg" || extension == ".webp" || extension == ".gif")
            {
                using (var stream = await file.OpenAsync(FileAccessMode.Read))
                {
                    var bitmap = new BitmapImage();
                    await bitmap.SetSourceAsync(stream);
                    ViewerImage.Source = bitmap;
                }
                ViewerImage.Visibility = Visibility.Visible;
                ViewerPlayerElement.Visibility = Visibility.Collapsed;
            }
            else if (extension == ".mp4" || extension == ".m4v" || extension == ".mkv" ||
                     extension == ".webm" || extension == ".mov" || extension == ".mp3" ||
                     extension == ".m4a" || extension == ".ogg" || extension == ".wav")
            {
                ViewerImage.Visibility = Visibility.Collapsed;
                ViewerPlayerElement.Visibility = Visibility.Visible;
                _viewerPlayer.Source = MediaSource.CreateFromStorageFile(file);
                _viewerPlayer.Play();
            }
            else
            {
                ViewerPanel.Visibility = Visibility.Collapsed;
                HomePanel.Visibility = Visibility.Visible;
                await Launcher.LaunchFileAsync(file);
            }
        }

        private async Task DownloadBrowserFileAsync(Uri uri)
        {
            if (uri == null) return;
            try
            {
                string extension = Path.GetExtension(uri.AbsolutePath).ToLowerInvariant();
                if (string.IsNullOrEmpty(extension)) extension = ".bin";
                string fileName = Uri.UnescapeDataString(Path.GetFileName(uri.AbsolutePath));
                if (string.IsNullOrWhiteSpace(fileName)) fileName = "Bittergiggle-download" + extension;

                var picker = new FileSavePicker();
                picker.SuggestedStartLocation = PickerLocationId.Downloads;
                picker.SuggestedFileName = fileName;
                picker.FileTypeChoices.Add("Arquivo " + extension, new List<string> { extension });

                StorageFile destination = await picker.PickSaveFileAsync();
                if (destination == null)
                {
                    SetStatus("Download cancelado pelo usuário");
                    return;
                }

                var operation = new BackgroundDownloader().CreateDownload(uri, destination);
                _activeDownloads.Add(operation);
                SetStatus("Download iniciado: " + destination.Name);
                IAsyncOperationWithProgress<DownloadOperation, DownloadOperation> startOperation = operation.StartAsync();
                _downloadStarts[operation] = startOperation;
                try
                {
                    await startOperation;
                    RememberDownload(destination);
                    SetStatus("Download concluído: " + destination.Name);
                }
                catch (OperationCanceledException)
                {
                    try { await destination.DeleteAsync(); } catch { }
                    SetStatus("Download cancelado: " + destination.Name);
                }
                finally
                {
                    _downloadStarts.Remove(operation);
                    _activeDownloads.Remove(operation);
                }
            }
            catch (Exception ex)
            {
                await ShowInfoAsync("FALHA NO DOWNLOAD", ex.Message);
            }
        }

        private async void Browser_NavigationStarting(WebView sender, WebViewNavigationStartingEventArgs args)
        {
            if (IsDirectDownload(args.Uri))
            {
                args.Cancel = true;
                await DownloadBrowserFileAsync(args.Uri);
            }
        }

        private async void Browser_UnviewableContentIdentified(WebView sender, WebViewUnviewableContentIdentifiedEventArgs args)
        {
            await DownloadBrowserFileAsync(args.Uri);
        }

        private void Browser_LongRunningScriptDetected(WebView sender, WebViewLongRunningScriptDetectedEventArgs args)
        {
            args.StopPageScriptExecution = false;
        }

        private static bool IsDirectDownload(Uri uri)
        {
            if (uri == null || !uri.IsAbsoluteUri || uri.Scheme != "http" && uri.Scheme != "https")
                return false;
            string extension = Path.GetExtension(uri.AbsolutePath).ToLowerInvariant();
            return BrowserDownloadExtensions.Contains(extension);
        }

        private void OpenBrowser(Uri uri)
        {
            HomePanel.Visibility = Visibility.Collapsed;
            ViewerPanel.Visibility = Visibility.Collapsed;
            BrowserPanel.Visibility = Visibility.Visible;
            Browser.Navigate(uri);
            AddressBox.Text = uri.ToString();
            AddressBox.Focus(FocusState.Programmatic);
        }

        private void BrowserBack_Click(object sender, RoutedEventArgs e)
        {
            if (Browser.CanGoBack) Browser.GoBack();
        }

        private void BrowserForward_Click(object sender, RoutedEventArgs e)
        {
            if (Browser.CanGoForward) Browser.GoForward();
        }

        private void BrowserHome_Click(object sender, RoutedEventArgs e)
        {
            OpenBrowser(new Uri("https://www.google.com/"));
        }

        private void BrowserClose_Click(object sender, RoutedEventArgs e)
        {
            CloseBrowser();
        }

        private void BrowserGo_Click(object sender, RoutedEventArgs e)
        {
            NavigateAddress();
        }

        private void AddressBox_KeyDown(object sender, KeyRoutedEventArgs e)
        {
            if (e.Key == VirtualKey.Enter)
            {
                NavigateAddress();
                e.Handled = true;
            }
        }

        private void NavigateAddress()
        {
            string text = (AddressBox.Text ?? string.Empty).Trim();
            if (string.IsNullOrWhiteSpace(text)) return;

            Uri target;
            if (Uri.TryCreate(text, UriKind.Absolute, out target) &&
                (target.Scheme == "http" || target.Scheme == "https"))
            {
                Browser.Navigate(target);
            }
            else if (text.Contains(".") && !text.Contains(" "))
            {
                Browser.Navigate(new Uri("https://" + text));
            }
            else
            {
                Browser.Navigate(new Uri("https://www.google.com/search?q=" + Uri.EscapeDataString(text)));
            }
            Browser.Focus(FocusState.Programmatic);
        }

        private void CloseBrowser()
        {
            BrowserPanel.Visibility = Visibility.Collapsed;
            HomePanel.Visibility = Visibility.Visible;
            FocusFirstMainButton();
        }

        private void ViewerBack_Click(object sender, RoutedEventArgs e)
        {
            CloseViewer();
        }

        private void CloseViewer()
        {
            _viewerPlayer.Pause();
            ViewerPanel.Visibility = Visibility.Collapsed;
            HomePanel.Visibility = Visibility.Visible;
            FocusFirstMainButton();
        }

        private void CoreWindow_KeyDown(CoreWindow sender, KeyEventArgs e)
        {
            if (e.VirtualKey == VirtualKey.GamepadB || e.VirtualKey == VirtualKey.Escape)
            {
                if (BrowserPanel.Visibility == Visibility.Visible)
                {
                    if (Browser.CanGoBack) Browser.GoBack();
                    else CloseBrowser();
                    e.Handled = true;
                }
                else if (ViewerPanel.Visibility == Visibility.Visible)
                {
                    CloseViewer();
                    e.Handled = true;
                }
            }
        }

        private async Task ShowInfoAsync(string title, string message)
        {
            var dialog = new ContentDialog
            {
                Title = title,
                Content = new TextBlock
                {
                    Text = message,
                    TextWrapping = TextWrapping.Wrap,
                    FontSize = 18
                },
                CloseButtonText = "FECHAR",
                DefaultButton = ContentDialogButton.Close,
                RequestedTheme = ElementTheme.Dark
            };
            await dialog.ShowAsync();
        }
    }
}
