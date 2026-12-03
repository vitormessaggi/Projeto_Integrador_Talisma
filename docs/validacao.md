# Validação — 18/11/2026

## Executado neste computador

| Verificação | Resultado e limite |
|---|---|
| Backend `mvnw.cmd verify` | 8 testes aprovados: 6 de integração e 2 de armazenamento/configuração. Inclui cadastro/aceite, exportação própria, isolamento, exclusão e revogação de sessão, além das regras existentes. |
| Migrations V1–V6 | Aplicadas/validadas em MySQL 8.0.46 descartável na porta 33307, esquema exclusivo `talisma_test`. Banco pessoal existente não foi usado. |
| Perfil `migrar` | JAR executado sem servidor HTTP, com credenciais de migrations separadas; esquema validado e processo encerrado com código zero. |
| Frontend | `npm run typecheck`, `npm run lint` e `npm run build` aprovados. OpenAPI regenerado da aplicação em execução e tipos TypeScript atualizados. |
| Playwright de UI | 7 cenários aprovados: responsividade/teclado, área protegida, cadastro minimizado, persistência/revisão da escolha e mapa bloqueado até autorização e removido na revogação. API HTTP de fixture determinística nos testes de UI; não simula persistência AWS. |
| Playwright integrado à API real local | 1 cenário adicional aprovado com conta fictícia descartável: login autenticado, solicitação de acesso, download JSON, exclusão, cookies removidos e token antigo recusado com 401. A conta foi excluída pelo teste. |
| E-mail/Mailpit ponta a ponta | Não executado: não havia Mailpit configurado nesta validação. O teste existente fica condicionado a `E2E_MAILPIT_URL` e API real. Não foi contado como aprovado. |
| Android | `:app:assembleDebug` e `:app:lintDebug` aprovados com JDK 21 e SDK 36. O relatório tem 84 avisos e zero erros; avisos de layout/API/recursos devem ser tratados em manutenção. Não havia dispositivo/emulador conectado para validação funcional nativa. |
| Documentos e scripts | `sincronizar-legais.py --check`, análise sintática dos scripts Python e `git diff --check` aprovados. O programa de migração ainda precisa de ensaio com o dump real e o RDS. |

O JDK 21 e o Chromium de testes foram obtidos das distribuições oficiais para executar as verificações. O JDK 21 foi extraído em `.local`, ignorado pelo Git. Java 25 permanece o runtime do backend. Os serviços temporários de testes são independentes da instância MySQL original.

## Artefatos

- API empacotada: `Dev BackEnd/imoveisapi/target/imoveisapi-0.0.1-SNAPSHOT.jar`.
- APK debug: `Dev Mobile/talisma-app/app/build/outputs/apk/debug/app-debug.apk`.
- Lint Android: `Dev Mobile/talisma-app/app/build/reports/lint-results-debug.html`.
- Relatórios JUnit: `Dev BackEnd/imoveisapi/target/surefire-reports/`.

Esses arquivos de build são locais e não devem ser adicionados ao Git.

## Reproduzir

Use um esquema exclusivo chamado `talisma_test`, forneça `TEST_DB_URL`, `TEST_DB_USER` e `TEST_DB_PASSWORD` e execute `mvnw.cmd verify`. O runner recusa ativar os testes de integração por URL que não termine nesse esquema. Em CI com Docker, `mvnw -Ptestcontainers verify` usa MySQL 8.4 descartável.

No frontend, execute typecheck, lint, build e `npm run e2e`. Sem `API_URL`, os testes de UI sobem a fixture local. Para exercitar dados reais de teste, configure `API_URL` para API de testes e forneça `E2E_CONTA_EMAIL`/`E2E_CONTA_SENHA` de conta fictícia previamente verificada. `dados.spec.ts` **exclui essa conta**. O teste de mapa na API real requer `E2E_IMOVEL_ID` de anúncio publicado com coordenadas. Nunca use conta pessoal ou banco operacional.

## Estado da implantação em 18/11/2026

Em 18/11, a configuração remota estava preparada e o provisionamento na conta ainda estava pendente.

Na conta, ainda validar: build da imagem Docker (Docker indisponível neste terminal), permissões do papel EC2, TLS do RDS 8.4, criação/leitura/remoção privada no S3, compensação de falhas, certificado IP e renovação, restore e conciliação de exclusões, saldo, reinício do laboratório e pipeline em GitHub Actions. Arquivos de pipeline foram preparados; não foram executados no GitHub.

Antes de apresentar, faça o roteiro integrado com frontend local e Android físico: cadastrar cliente fictício, verificar código no Mailpit pelo túnel, registrar aceite, publicar imóvel como administrador, buscar/favoritar, solicitar/confirmar visita, enviar foto pelo corretor, exportar dados e excluir a conta. Guarde evidências sem senhas, tokens ou documentos.

## Limpeza realizada

Removidos `.env.example`, `Animal.java`, validador CPF Java sem uso após minimização, prompt de orquestração mobile desatualizado, tela/layout antigos de termos substituídos e strings de conteúdo obsoleto. Removidos 15 arquivos de pesos/itálicos Poppins sem importação no Next.js; preservados Regular, SemiBold, Bold e a licença OFL. Documentação histórica, keystore acadêmico ainda usado pelo Gradle e migrations anteriores foram preservados. Nenhum `.env` privado foi apagado.

## Validação do Learner Lab em 20/11/2026

- A API na EC2 retornou `UP` e acessou Aurora MySQL por TLS 1.3.
- O Aurora retornou 10 imóveis publicados para venda e 10 para locação. O S3 retornou 40 objetos de foto, dois por prefixo `imoveis/<id>/`, com acesso público bloqueado.
- O frontend local conectado por HTTPS à EC2 exibiu as duas listagens e uma galeria de cada finalidade.
- Pela API, passaram o cadastro de cliente fictício, a verificação de e-mail pelo Mailpit, o login, o favorito e a confirmação de visita. A integração Android com esse endpoint AWS ficou pendente nessa execução.

[Guia da AWS](aws.md) · [Passo a passo atual](rodar-aplicacao.md)

A alteração pré-existente de uma linha na rota pública de fotos do frontend foi preservada.

## Verificação de entrega — 02/12/2026

| Verificação | Resultado e limite |
|---|---|
| GitHub Actions | Android, backend e frontend aprovados no [run 26](https://github.com/vitormessaggi/Projeto_Integrador_Talisma/actions/runs/46979260173), revisão `2457dba`. A instalação Android passou a listar os pacotes suportados explicitamente, removendo a dependência do pacote descontinuado `tools`. |
| Consolidação | `chatbot`, `codex/cadastro-equipe`, `codex/treinamento-lgpd-corretores` e `feature/doc-ciberseguranca` foram integradas e removidas após a conferência de ancestralidade. Somente `main` permanece. O código antigo do chatbot já havia sido incorporado e evoluído para FastAPI; essa implementação foi preservada. |
| Web local | Typecheck, lint e build aprovados. Playwright: 9 aprovados, 2 não executados (Mailpit e conta descartável real ausentes). Busca e navegação por teclado verificadas em 320, 768 e 1600 px. Os testes de vitrine agora também rodam no CI. |
| Dependências web | Atualização compatível do lockfile; `npm audit` retornou zero vulnerabilidades após a atualização. |
| Android local | Debug, release assinado e lint compilados com JDK 21 / SDK 36. Lint: zero erros e 87 avisos. APKs compilados com `API_URL=https://18.234.173.76`. |
| Android no emulador | Pixel 9, imagem Android API 37.1. Em modo demonstração: navegação, busca de locação, detalhe, galeria, favorito persistindo após login e abertura da solicitação de visita conferidos. Detalhe e formulário de visita conferidos com fonte 130%; rotação e rolagem sem fechamento inesperado. Com demonstração desligada e HTTPS validado: início, catálogo de venda/locação, detalhes, fotos reais, favoritos como visitante e consulta à Lia aprovados na AWS. Nenhum erro AndroidRuntime observado. Não equivale a teste em aparelho físico ou API 24. |
| Orientações mobile | Corrigidas as credenciais de demonstração nos guias: senha `12345678` e código `123456`, conforme os dados e o servidor simulado atuais. |
| Integração AWS | Certificado antigo substituído por certificado Let's Encrypt para `18.234.173.76`, após acesso via AWS MCP e SSM. SAN e confiança TLS conferidos externamente; nenhuma validação TLS foi desativada nos clientes. Catálogo com 10 imóveis de venda e 11 de locação: todos os 21 detalhes e as 41 fotos anunciadas responderam corretamente por HTTPS. |
| Renovação HTTPS | Certificado atual válido até 09/12/2026 às 13:22 UTC. Timer Certbot ativo e hook de recarga do Nginx instalado. `certbot renew --dry-run --run-deploy-hooks` aprovado. Se o laboratório mudar o IP público, será necessário emitir certificado para o novo endereço e atualizar os clientes. |
| Web com AWS | Frontend local conectado à API real. Playwright em 320, 390, 768 e 1440 px: início, busca de locação, detalhe, troca de foto, favorito persistido, Lia e retorno ao catálogo aprovados. Zero erros JavaScript e zero transbordamento horizontal nesses cenários. |
| Lia com AWS | Consulta de locação, orientação sobre visitas e pergunta fora do escopo aprovadas. Integração com catálogo e links conferidos no navegador e Android. Groq não está configurado; o serviço responde pelos fluxos determinísticos disponíveis. |
| Autenticação com AWS | Conta administrativa de laboratório: login, perfil, listagem de equipe, renovação de sessão e logout aprovados. Refresh anterior e token após logout recusados com 401. Credenciais e tokens não foram incluídos nas evidências. |
| Limites desta execução | Não foram repetidos em produção cadastro/verificação de e-mail, recuperação de senha, criação/confirmação de visita, upload, exportação e exclusão de conta. O envio atual usa Resend; os testes condicionais de Mailpit não validam esse provedor. Android autenticado foi exercitado em demonstração; Android com AWS foi exercitado como visitante. |

Evidências locais desta execução: `.local/validacao/` (capturas e hierarquias Android, capturas web e resultados JSON da AWS) e `Dev FrontEnd/talisma-imoveis/test-results/`. APK release assinado para a API real: `.local/entrega/Talisma-Imoveis-1.0.apk`, SHA-256 `2DC424051CF29B9CFA34070C7E79FAE0A9487EEF134780888CD025314DE15D05`. Não adicionar APKs, logs privados, chaves ou credenciais ao Git.

## Correção da troca de cliente para corretor — 02/12/2026

O Android usava o mesmo menu de perfil para todos os usuários e oferecia ao corretor apenas a seleção de imóveis para fotos. O login comum também exigia papel CLIENTE. A correção reconhece o papel devolvido pela API, abre um painel próprio para o corretor e mantém um acesso a esse painel no perfil. Contatos e visitas atribuídos ao corretor agora podem ser consultados e atualizados, com confirmação das alterações. Imóveis e fotos continuam acessíveis pelo painel.

Sair remove as telas da conta anterior da pilha. Uma resposta atrasada do perfil anterior não pode sobrescrever o usuário atual ou recriar uma sessão após logout. O detalhe do imóvel e os formulários de cliente respeitam a sessão de corretor. No site, login e renovação encaminham o corretor para o painel mesmo quando o endereço de retorno veio de um anúncio visitado como cliente; logout limpa os cookies locais mesmo se a sessão remota expirou.

- Android instrumentado, Pixel 9 / API 37.1: troca cliente → logout → corretor pelo login comum; menus por perfil; reabertura pelo launcher; proteção contra resposta atrasada; recusa de acesso de cliente aos atendimentos internos; solicitação fictícia de visita, atendimento pelo corretor, confirmação/conclusão e consulta do resultado pelo cliente. Os dados fictícios são separados da instalação de entrega pelo applicationId `.qa`.
- Android com AWS: login comum de corretor, painel com os mesmos 3 contatos e 3 visitas devolvidos pela API, troca de aba e ida/volta pelo perfil aprovados. O teste consultou o pedido pendente sem alterar seu estado nem enviar notificações a clientes.
- Web: regressão em 390 e 1280 px cobre envio de interesse por cliente, logout, entrada do corretor com retorno de anúncio, contato visível no painel, recarga, renovação e nova entrada de cliente. Há cenário adicional de logout com refresh recusado. Essas mutações usam somente a fixture descartável.
- O CI compila o APK dos testes instrumentados e executa a regressão web. A execução dos testes Android exige um dispositivo conectado: `gradlew.bat :app:connectedQaAndroidTest -PapiUrl=https://18.234.173.76`. O cenário opcional com AWS exige credenciais locais fornecidas ao runner; não há credenciais de produção no código.
- Resultado local final: typecheck, lint e build web aprovados; 12 cenários Playwright aprovados. Android: 5 cenários instrumentados aprovados com dados fictícios e 1 cenário opcional não executado nessa bateria por ausência de credenciais no runner. O cenário opcional foi executado separadamente com a AWS e também passou. Release assinado e lint aprovados.
- Entrega atualizada: versão Android `1.0.1` / versionCode `2`, instalada por atualização no emulador. APK `.local/entrega/Talisma-Imoveis-1.0.1.apk`, SHA-256 `4F4BA78562BA13BDBCDDC2F97F0BC9CEC64AD86AA0CE8E09CFE82CBD37D31B5A`. Não houve alteração nas regras do backend nem nos dados dos pedidos reais.

O fluxo de confirmação/conclusão foi exercitado com dados fictícios. E-mail real já havia sido confirmado pelo usuário; nenhum novo envio a pessoas foi provocado por essa validação. Aparelho físico e Android API 24 continuam fora desta execução.

## Vídeo do Android e cadastro nativo de imóvel — 02/12/2026

O aplicativo passou a oferecer **Cadastrar imóvel** em **Imóveis e fotos**. O formulário nativo tem
três etapas, permite escolher um proprietário existente ou cadastrar um novo e usa as rotas
`/api/v1/gestao/proprietarios` e `/api/v1/gestao/imoveis` no modo real. O resultado é um rascunho:
aprovação e publicação seguem o fluxo existente do painel de gestão. Após salvar, o corretor pode
abrir a tela de fotos. No modo demonstração, os rascunhos ficam persistidos na área privada do app,
visíveis somente ao corretor correspondente e excluídos do catálogo público.

- Release assinado, QA, APK instrumentado e lint aprovados localmente. Lint sem erros, com 89 avisos.
- Bateria instrumentada no Pixel 9 / API 37.1: **6 cenários aprovados**, **1 cenário opcional de AWS
  não executado** nesta bateria. O novo cenário preenche as três etapas, confere a validação de campo
  obrigatório, revisa a etapa anterior, salva e lê o rascunho, abre fotos, envia uma foto simulada e
  verifica que um cliente não pode consultar o rascunho nem encontrá-lo no catálogo público.
- A gravação utiliza a API Android do Playwright e o `screenrecord` do emulador. São telas reais do
  APK nativo, sem site responsivo ou WebView. Captura em retrato, 720 × 1616, montagem H.264 a 30 fps,
  sem áudio, com seis capítulos e cartões identificando o uso de dados fictícios.
- Roteiro gravado: busca e detalhes; favorito e login do cliente; solicitação de visita; logout e
  login de corretor; recebimento do contato e confirmação; cadastro de imóvel em rascunho; escolha
  de imagem no seletor Android e envio; confirmação consultada pelo cliente; Lia, privacidade e logout.
- Scripts reproduzíveis em `Dev Mobile/scripts/`. Vídeo e capturas ficam fora do Git em
  `.local/entrega/Talisma-Mobile-Demonstracao.mp4` e `.local/entrega/video-mobile/`.
- APK atualizado instalado no emulador: **1.0.2 / versionCode 3**,
  `.local/entrega/Talisma-Imoveis-1.0.2.apk`, SHA-256
  `33538A56493CD88B56D2F9BEF376CACD0E67E3FA3523F278620EA2D998EF49AD`.

Os pedidos e os imóveis gravados neste vídeo são do modo demonstração da instalação `.qa`.
O cadastro nativo e o envio da foto de rascunho foram exercitados nesse modo; não foram criados
imóveis ou alterados pedidos reais na AWS nesta gravação. A execução anterior com AWS continua
documentada nas seções anteriores, sem ampliar seu escopo para o novo cadastro nativo.
