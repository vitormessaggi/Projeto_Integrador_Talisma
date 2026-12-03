/* Grava o APK nativo via Playwright Android + screenrecord. Não abre site ou WebView. */
const fs = require('node:fs');
const path = require('node:path');
const { spawn, execFileSync } = require('node:child_process');
const ROOT = path.resolve(__dirname, '../..');
const { _android } = require(path.join(ROOT, 'Dev FrontEnd/talisma-imoveis/node_modules/playwright-core'));
const ADB = process.env.ADB || path.join(process.env.LOCALAPPDATA, 'Android/Sdk/platform-tools/adb.exe');
const PKG = 'br.com.talisma.imoveis.qa'; // instalação separada: preserva a conta real do usuário
const OUT = path.join(ROOT, '.local/entrega/video-mobile');
const PHASE = Number(process.env.PHASE || 0);
const pause = ms => new Promise(r => setTimeout(r, ms));
let device, recording, started;
fs.mkdirSync(OUT, { recursive: true });
function adb(args, input) { return execFileSync(ADB, ['-s', 'emulator-5554', ...args], { input, timeout: 45000 }).toString(); }
function id(name) { return { res: `${PKG}:id/${name}` }; }
async function info(selector) { try { return await device.info(selector); } catch { return null; } }
async function wait(selector, timeout = 20000) {
  const end = Date.now() + timeout;
  while (Date.now() < end) { const v = await info(selector); if (v) return v; await pause(250); }
  throw new Error(`Tela não exibiu ${JSON.stringify(selector)}`);
}
async function tap(selector, delay = 850) { await wait(selector); await device.tap(selector); await pause(delay); }
async function button(name, delay) { return tap(id(name), delay); }
async function fill(name, value, delay = 600) { await wait(id(name)); await device.fill(id(name), value); await pause(delay); }
async function swipe(up = true) {
  await device.shell(`input swipe 540 ${up ? 1850 : 700} 540 ${up ? 750 : 1850} 550`); await pause(650);
}
async function find(name) {
  for (let n = 0; n < 7; n++) { if (await info(id(name))) return; await swipe(); }
  throw new Error(`Campo não encontrado: ${name}`);
}
async function field(name, value) { await find(name); await fill(name, value); }
async function back() { await device.shell('input keyevent 4'); await pause(900); }
async function shot(name) { fs.writeFileSync(path.join(OUT, `${name}.png`), await device.screenshot()); }
async function chapter(name, task) {
  console.log(`Gravando ${name}`);
  const remote = `/sdcard/talisma-video-${name}.mp4`;
  started = Date.now();
  recording = spawn(ADB, ['-s', 'emulator-5554', 'shell', 'screenrecord', '--size', '720x1616', '--bit-rate', '5000000', '--time-limit', '180', remote], { stdio: ['ignore', 'ignore', 'pipe'] });
  let stderr = ''; recording.stderr.on('data', x => stderr += x);
  await pause(900);
  try { await task(); await pause(1500); await shot(name); }
  finally {
    await device.shell('pkill -2 screenrecord').catch(() => {});
    await Promise.race([new Promise(r => recording.once('close', r)), pause(3500)]);
    recording = null;
    adb(['pull', remote, path.join(OUT, `${name}.mp4`)]);
    const duration = (Date.now() - started) / 1000;
    console.log(`Concluído ${name} (${duration.toFixed(1)}s) ${stderr.trim()}`);
    if (duration >= 178) throw new Error('Capítulo excedeu o limite do gravador Android');
  }
}
async function login(email) {
  await button('btnEntrar');
  await fill('edtEmail', email);
  await fill('edtSenha', '12345678');
  await pause(1000); await button('btnEntrar', 1800);
}
async function sair() {
  await find('btnSair'); await button('btnSair');
  await tap({ res: 'android:id/button1' }, 1200);
}
async function prepare() {
  adb(['install', '-r', path.join(ROOT, 'Dev Mobile/talisma-app/app/build/outputs/apk/qa/app-qa.apk')]);
  adb(['shell', 'am', 'force-stop', PKG]);
  adb(['shell', 'pm', 'clear', PKG]);
  adb(['shell', `run-as ${PKG} mkdir -p shared_prefs`]);
  adb(['shell', `run-as ${PKG} sh -c 'cat > shared_prefs/config.xml'`], '<?xml version="1.0" encoding="utf-8"?><map><boolean name="modo_demonstracao" value="true"/><boolean name="localizacao_pedida" value="true"/></map>');
  adb(['shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0']);
  adb(['shell', 'settings', 'put', 'system', 'user_rotation', '0']);
  adb(['shell', 'settings', 'put', 'system', 'show_touches', '1']);
  adb(['push', path.join(ROOT, 'Dev Mobile/talisma-app/app/src/main/assets/fake/fotos/imovel_01_1.jpg'), '/sdcard/Pictures/talisma-demonstracao.jpg']);
  adb(['shell', 'am', 'broadcast', '-a', 'android.intent.action.MEDIA_SCANNER_SCAN_FILE', '-d', 'file:///sdcard/Pictures/talisma-demonstracao.jpg']);
  adb(['shell', 'am', 'start', '-n', `${PKG}/br.com.talisma.imoveis.HomeActivity`]);
}
async function main() {
  if (PHASE === 0) await prepare();
  [device] = (await _android.devices()).filter(d => d.serial() === 'emulator-5554');
  if (!device) throw new Error('Emulador Android não conectado');
  device.setDefaultTimeout(10000);
  await pause(1500);
  if (PHASE <= 1) await chapter('01-visitante', async () => {
    await wait(id('btnBuscar')); await pause(2500);
    await button('spnTipo'); await tap({ text: 'Casa' });
    await button('btnBuscar', 1700);
    await wait({ text: 'Casa Moderna com Piscina' }); await pause(1800);
    await tap({ text: 'Casa Moderna com Piscina' }, 1800);
    await pause(2200); await swipe(); await pause(1500); await swipe(false);
    await button('btnFavorito'); await pause(1500);
    await back(); await button('nav_favoritos', 1200); await pause(1800);
    await button('nav_perfil'); await login('cliente@teste.com');
    await wait(id('itemMeusContatos')); await pause(1800);
    await button('itemDadosPessoais'); await pause(1800); await back();
    await button('nav_favoritos', 1400); await pause(1500);
    await tap({ text: 'Casa Moderna com Piscina' }, 1700);
  });
  if (PHASE <= 2) await chapter('02-agendar-visita', async () => {
    await button('btnInteresse', 1700);
    await wait(id('edtData')); await pause(1500);
    await button('edtData'); await pause(1600);
    await tap({ res: `${PKG}:id/confirm_button` }).catch(() => tap({ text: /OK|Confirmar|Salvar/ }));
    await button('chipManha');
    await find('edtMensagem'); await fill('edtMensagem', 'Gostaria de conhecer o imovel. Podemos agendar uma visita pela manha?');
    await find('btnEnviarSolicitacao'); await pause(1600); await button('btnEnviarSolicitacao', 1700);
    await wait({ text: 'Solicitação enviada!' }); await pause(2200);
    await tap({ text: 'Ver meus contatos' }, 1600); await pause(2300);
    await back(); // detalhe
    await back(); // favoritos
    await button('nav_perfil', 900); await sair();
    await login('corretor@teste.com');
    await wait(id('abasAtendimentos')); await pause(2200);
  });
  if (PHASE <= 3) await chapter('03-corretor', async () => {
    await pause(2000);
    await button('btnStatusAtendimento'); await tap({ text: 'Em atendimento' });
    await tap({ res: 'android:id/button1' }, 1500); await pause(1800);
    await tap({ text: 'Visitas', clazz: 'android.widget.TextView' }, 1600); await pause(1600);
    await button('btnStatusAtendimento'); await tap({ text: 'Confirmada' });
    await tap({ res: 'android:id/button1' }, 1600); await pause(2000);
    await button('btnPerfilCorretor'); await pause(1800);
    await button('itemPainelCorretor', 1300);
    await button('btnImoveisCorretor', 1700); await pause(1600);
    await button('btnCadastrarImovel', 1000);
  });
  if (PHASE <= 4) await chapter('04-cadastrar-imovel', async () => {
    await pause(1600);
    await field('edtNomeProprietario', 'Marina Demonstracao');
    await field('edtTelefoneProprietario', '11900000000');
    await field('edtTituloImovel', 'Casa com quintal em Barueri');
    await field('edtDescricaoImovel', 'Casa com tres quartos, sala ampla, cozinha e quintal. Imovel ficticio para demonstracao.');
    await button('btnEtapaSeguinte'); await pause(1200);
    await field('edtPrecoImovel', '480000'); await field('edtAreaImovel', '120');
    await field('edtQuartosImovel', '3'); await field('edtBanheirosImovel', '2'); await field('edtVagasImovel', '2');
    await button('btnEtapaSeguinte'); await pause(1300);
    await field('edtCepImovel', '06400000'); await field('edtUfImovel', 'SP');
    await field('edtCidadeImovel', 'Barueri'); await field('edtBairroImovel', 'Centro');
    await field('edtRuaImovel', 'Rua das Flores'); await field('edtNumeroImovel', '120');
    await pause(1800); await button('btnEtapaSeguinte', 1800);
    await wait({ text: 'Imóvel cadastrado!' }); await pause(2500);
    await tap({ text: 'Adicionar fotos' }, 1300);
    await wait(id('btnGaleria')); await pause(1800);
  });
  if (PHASE <= 5) await chapter('05-fotos-e-confirmacao', async () => {
    await button('btnGaleria', 1600);
    // A foto é previamente copiada dos próprios assets do aplicativo para o MediaStore do emulador.
    await tap({ desc: /^Photo taken on.*|^Foto tirada em.*/ }, 1000);
    await tap({ text: /Adicionar.*|Add.*|Done|Concluir/ }, 1300);
    await wait(id('btnEnviarFotos')); await pause(1400); await button('btnEnviarFotos', 2500);
    await pause(2500); await back(); // lista do corretor
    await wait({ text: 'Casa com quintal em Barueri' }); await pause(2000);
    await back(); // painel
    await sair(); await login('cliente@teste.com');
    await button('itemMeusContatos', 1500); await pause(2000);
    await wait({ text: 'Confirmada' }); await pause(2500);
  });
  if (PHASE <= 6) await chapter('06-lia-e-privacidade', async () => {
    await back();
    await button('btnAbrirLia', 1000); await pause(1600);
    await button('atalhoLiaVisita', 4500);
    await wait({ text: /^Lia\n[\s\S]+$/ }, 30000); await pause(2500);
    await back(); await button('itemTermos', 1400); await pause(2000);
    await swipe(); await pause(1600); await back();
    await sair(); await pause(2000);
  });
}
main().catch(async e => {
  console.error(e.stack);
  if (device) await shot('erro').catch(() => {});
  process.exitCode = 1;
}).finally(async () => {
  if (device) await device.shell('settings put system show_touches 0').catch(() => {});
  setTimeout(() => process.exit(process.exitCode || 0), 1500);
  if (device) await device.close().catch(() => {});
});
