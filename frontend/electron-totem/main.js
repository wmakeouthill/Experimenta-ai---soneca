const { app, BrowserWindow, Menu, ipcMain, dialog } = require('electron');
const { autoUpdater } = require('electron-updater');
const fs = require('fs');
const path = require('path');
const { resolveTefDriver } = require('./tef');
const { criarResultadoErro } = require('./tef/tef-driver');
const { criarStoreConfirmacoes } = require('./tef/confirmacoes-pendentes');
const { imprimir } = require('./print');
const loja = require('./loja');
const { criarAtualizador, avisarVersaoAtualizada } = require(app.isPackaged
  ? path.join(process.resourcesPath, 'atualizacao.js')
  : '../electron/atualizacao');

let mainWindow = null;
let urlTotem = null;
let atualizador;
let avisoAtualizacao = null;

function publicarAvisoAtualizacao(aviso) {
  avisoAtualizacao = aviso;
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send('atualizacao:aviso', aviso);
  }
}

ipcMain.handle('atualizacao:estado', () => avisoAtualizacao);

function loadLocalEnv() {
  const envPath = app.isPackaged
    ? path.join(app.getPath('userData'), '.env')
    : path.join(__dirname, '.env');
  if (!fs.existsSync(envPath)) {
    return;
  }

  const lines = fs.readFileSync(envPath, 'utf8').split(/\r?\n/);
  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line || line.startsWith('#')) {
      continue;
    }

    const separatorIndex = line.indexOf('=');
    if (separatorIndex <= 0) {
      continue;
    }

    const key = line.slice(0, separatorIndex).trim();
    const value = line.slice(separatorIndex + 1).trim().replace(/^["']|["']$/g, '');
    if (key && process.env[key] === undefined) {
      process.env[key] = value;
    }
  }
}

function isDevelopmentMode() {
  return process.env.NODE_ENV === 'development' || process.argv.includes('--dev') || !app.isPackaged;
}

function readBoolean(name, defaultValue) {
  const value = process.env[name];
  if (value === undefined || value === '') {
    return defaultValue;
  }
  return ['1', 'true', 'sim', 'yes', 'on'].includes(value.toLowerCase());
}

function readNumber(name, defaultValue) {
  const value = Number(process.env[name]);
  return Number.isFinite(value) && value > 0 ? value : defaultValue;
}

function getTotemUrl(isDevelopment) {
  if (process.env.TOTEM_URL) {
    return process.env.TOTEM_URL;
  }

  if (isDevelopment) {
    return process.env.TOTEM_DEV_URL || 'http://localhost:4200/autoatendimento';
  }

  return process.env.TOTEM_PRODUCTION_URL || 'https://experimentaaisoneca.app/autoatendimento';
}

function arquivoLoja() {
  return path.join(app.getPath('userData'), 'totem-config.json');
}

// TOTEM_URL manda e pula a escolha. Sem loja salva, pergunta; null = Cancelar.
async function resolverUrlInicial() {
  const base = getTotemUrl(isDevelopmentMode());
  if (process.env.TOTEM_URL) {
    return base;
  }

  const salva = loja.lerLojaSalva(arquivoLoja());
  if (salva) {
    return loja.urlComLoja(base, salva);
  }

  const slug = await loja.perguntarLoja(dialog, null, await loja.buscarLojas(base), null);
  if (!slug) {
    return null;
  }
  loja.salvarLoja(arquivoLoja(), slug);
  return loja.urlComLoja(base, slug);
}

async function trocarLoja() {
  if (process.env.TOTEM_URL) {
    await dialog.showMessageBox(mainWindow, {
      type: 'info',
      title: 'Loja do totem',
      message: 'Este totem abre o endereço fixo da variável TOTEM_URL.',
      detail: 'Para escolher a loja por aqui, apague a variável (README do totem, seção “Loja do totem”).',
    });
    return;
  }

  const base = getTotemUrl(isDevelopmentMode());
  const atual = loja.lerLojaSalva(arquivoLoja());
  const slug = await loja.perguntarLoja(dialog, mainWindow, await loja.buscarLojas(base), atual);
  if (!slug) {
    return;
  }

  loja.salvarLoja(arquivoLoja(), slug);
  // O login guarda a loja no token: sem apagar, o totem seguiria na loja antiga.
  // Sai da página antes, para o app não regravar login e carrinho que ainda estão em memória.
  await mainWindow.loadURL('about:blank');
  await mainWindow.webContents.session.clearStorageData({ storages: ['localstorage'] });
  urlTotem = loja.urlComLoja(base, slug);
  await mainWindow.loadURL(urlTotem);
}

function getMobileUserAgent() {
  return (
    process.env.TOTEM_USER_AGENT ||
    'Mozilla/5.0 (Linux; Android 13; Totem) AppleWebKit/537.36 ' +
      '(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36'
  );
}

function configureChromiumFlags() {
  app.commandLine.appendSwitch('touch-events', 'enabled');
  app.commandLine.appendSwitch('overscroll-history-navigation', '0');
  app.commandLine.appendSwitch('disable-pinch');
  app.commandLine.appendSwitch('autoplay-policy', 'no-user-gesture-required');

  if (process.platform === 'win32') {
    app.commandLine.appendSwitch('high-dpi-support', '1');
    app.commandLine.appendSwitch('force-device-scale-factor', process.env.TOTEM_SCALE_FACTOR || '1');
  }
}

function createWindow() {
  const isDevelopment = isDevelopmentMode();
  const fullscreen = readBoolean('TOTEM_FULLSCREEN_ENABLED', true);
  const kiosk = readBoolean('TOTEM_KIOSK_ENABLED', !isDevelopment);
  const showMenu = readBoolean('TOTEM_SHOW_MENU', isDevelopment);
  const mobileEmulation = readBoolean('TOTEM_MOBILE_EMULATION_ENABLED', true);
  const width = readNumber('TOTEM_WINDOW_WIDTH', 430);
  const height = readNumber('TOTEM_WINDOW_HEIGHT', 932);

  mainWindow = new BrowserWindow({
    width,
    height,
    minWidth: 360,
    minHeight: 640,
    fullscreen,
    kiosk,
    title: 'Experimenta ai - Totem',
    backgroundColor: '#ffffff',
    autoHideMenuBar: !showMenu,
    show: false,
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      sandbox: false,
      preload: path.join(__dirname, 'preload.js'),
      devTools: readBoolean('TOTEM_DEVTOOLS_ENABLED', isDevelopment),
    },
  });

  if (mobileEmulation) {
    mainWindow.webContents.setUserAgent(getMobileUserAgent());
  }

  if (!showMenu) {
    Menu.setApplicationMenu(null);
    mainWindow.setMenuBarVisibility(false);
  }

  mainWindow.loadURL(urlTotem);

  mainWindow.once('ready-to-show', () => {
    mainWindow.show();
    mainWindow.focus();
  });

  mainWindow.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));

  mainWindow.webContents.on('did-fail-load', (_event, errorCode, errorDescription, validatedURL) => {
    console.error('Erro ao carregar totem:', errorCode, errorDescription, validatedURL);
  });

  mainWindow.webContents.on('before-input-event', (event, input) => {
    const isUpdateShortcut =
      input.key.toLowerCase() === 'u' && input.control && input.shift && input.type === 'keyDown';
    const isDevToolsShortcut =
      input.key.toLowerCase() === 'i' && input.control && input.shift && input.type === 'keyDown';
    const isReloadShortcut = input.key.toLowerCase() === 'r' && input.control && input.type === 'keyDown';
    const isFullscreenShortcut = input.key === 'F11' && input.type === 'keyDown';
    const isLojaShortcut =
      input.key.toLowerCase() === 'l' && input.control && input.shift && input.type === 'keyDown';

    if (isUpdateShortcut) {
      event.preventDefault();
      void atualizador.verificar(true);
      return;
    }

    if (isLojaShortcut) {
      event.preventDefault();
      trocarLoja().catch(error => console.error('Erro ao trocar a loja do totem:', error));
      return;
    }

    if (isDevToolsShortcut && readBoolean('TOTEM_DEVTOOLS_ENABLED', isDevelopment)) {
      mainWindow.webContents.toggleDevTools();
      event.preventDefault();
      return;
    }

    if (isReloadShortcut && isDevelopment) {
      mainWindow.reload();
      event.preventDefault();
      return;
    }

    if (isFullscreenShortcut && !kiosk) {
      mainWindow.setFullScreen(!mainWindow.isFullScreen());
      event.preventDefault();
    }
  });

  if (readBoolean('TOTEM_DEVTOOLS_OPEN', false)) {
    mainWindow.webContents.openDevTools({ mode: 'detach' });
  }
}

function registerIpcHandlers() {
  const tefDriver = resolveTefDriver(process.env);
  const confirmacoes = criarStoreConfirmacoes({
    diretorio: path.join(app.getPath('userData'), 'tef-confirmacoes-pendentes'),
  });
  console.log(`Driver TEF ativo: ${tefDriver.nome}`);

  ipcMain.handle('totem:tef:iniciar-pagamento', async (_event, payload) => {
    try {
      const resultado = await tefDriver.iniciarPagamento(payload);
      // Aprovado = dinheiro ja capturado. A pendencia so sai do disco quando o renderer
      // avisar que o backend gravou.
      confirmacoes.registrar(resultado);
      return resultado;
    } catch (error) {
      console.error('Erro no driver TEF (iniciar):', error);
      return criarResultadoErro('Falha inesperada no TEF do totem.');
    }
  });

  ipcMain.handle('totem:tef:confirmacoes-pendentes', () => confirmacoes.listar());

  ipcMain.handle('totem:tef:confirmacao-registrada', (_event, correlationId) => {
    confirmacoes.concluir(correlationId);
  });

  // Impressao nao e caminho de dinheiro: o pedido ja esta pago e gravado quando chega aqui,
  // entao erro de impressora volta como { sucesso: false } e nunca derruba a venda.
  ipcMain.handle('totem:imprimir', (_event, payload) => imprimir(payload || {}));

  ipcMain.handle('totem:tef:cancelar-pagamento', async (_event, payload) => {
    try {
      return await tefDriver.cancelarPagamento(payload || {});
    } catch (error) {
      console.error('Erro no driver TEF (cancelar):', error);
      return criarResultadoErro('Falha inesperada no TEF do totem.');
    }
  });
}

loadLocalEnv();
configureChromiumFlags();
registerIpcHandlers();

app.whenReady().then(async () => {
  urlTotem = await resolverUrlInicial();
  if (!urlTotem) {
    app.quit();
    return;
  }

  atualizador = criarAtualizador({
    app,
    updater: autoUpdater,
    dialog,
    atualizarMenu: () => {},
    atualizarProgresso: valor => {
      if (mainWindow && !mainWindow.isDestroyed()) {
        mainWindow.setProgressBar(valor);
        mainWindow.webContents.send('atualizacao:progresso', valor);
      }
    },
    avisarAtualizacaoPronta: versao => publicarAvisoAtualizacao(
      versao ? { tipo: 'pronta', versao } : null
    ),
    antesDeInstalar: async () => {},
  });
  createWindow();
  avisarVersaoAtualizada(app, dialog, (_anterior, versao) => {
    publicarAvisoAtualizacao({ tipo: 'concluida', versao });
  });
  void atualizador.verificar(false);
  setInterval(() => { void atualizador.verificar(false); }, 6 * 60 * 60 * 1000).unref();

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) {
      createWindow();
    }
  });
}).catch(error => {
  console.error('Erro ao abrir o totem:', error);
  dialog.showErrorBox('Totem', `Não foi possível abrir o totem: ${error.message}`);
  app.quit();
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') {
    app.quit();
  }
});
