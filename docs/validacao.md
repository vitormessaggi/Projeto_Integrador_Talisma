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
