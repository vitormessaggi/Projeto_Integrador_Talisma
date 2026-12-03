# Gravação do aplicativo Android

`gravar-demonstracao.cjs` usa a API Android do Playwright para tocar e preencher as telas do APK
nativo. O `screenrecord` do Android captura somente a tela do emulador, em 720 × 1616 pixels.
Não há navegador, site responsivo ou WebView na gravação.

O roteiro utiliza a instalação **br.com.talisma.imoveis.qa**, com dados fictícios do modo demonstração.
O script limpa somente essa instalação antes da gravação. A instalação de entrega, suas sessões,
os imóveis e os pedidos da AWS são preservados. Deixe o emulador sem interação durante a captura.

Sequência: busca e favorito como visitante; login do cliente e solicitação de visita; logout e login
do corretor; atendimento e confirmação; cadastro de imóvel em rascunho; escolha e envio de foto;
consulta da confirmação pelo cliente; Lia, leitura dos termos e logout. O cadastro não publica o
imóvel: a aprovação segue o fluxo do painel de gestão.

Pré-requisitos: Node, dependências instaladas do frontend, SDK/ADB, emulador `emulator-5554`,
APK QA compilado e driver Android do Playwright (`npx playwright install android` no frontend).
Para compilar, configure a origem HTTPS da API em `local.properties` conforme o projeto Android.

Na raiz do repositório:

```powershell
node 'Dev Mobile/scripts/gravar-demonstracao.cjs'
python -m pip install --target .local/video-python imageio-ffmpeg
python -m pip install Pillow
python 'Dev Mobile/scripts/montar-demonstracao.py'
```

O montador também aceita `FFMPEG` apontando para uma instalação completa do executável.
Ele adiciona cartões de capítulos, normaliza para H.264/30 fps e decodifica o arquivo inteiro
para verificar sua integridade. A captura permanece sem áudio.

Saídas locais, fora do Git: `.local/entrega/Talisma-Mobile-Demonstracao.mp4`,
`.local/entrega/Talisma-Mobile-Capitulos.json` e trechos/capturas em `.local/entrega/video-mobile/`.
Os cartões identificam o modo demonstração e o uso de dados fictícios.
