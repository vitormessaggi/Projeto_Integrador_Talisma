package br.com.talisma.imoveis;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.*;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import br.com.talisma.imoveis.dados.*;
import br.com.talisma.imoveis.util.Tarefas;

/** Usa o applicationId .qa: não apaga a sessão nem os rascunhos da instalação de entrega. */
public class TrocaDeContaTest {
    private Context context;

    @Before public void preparar() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(context.getPackageName().endsWith(".qa"));
        Sessao.limpar(context);
        Preferencias.setModoDemonstracao(context, true);
        Preferencias.setSimularFalhaRede(context, false);
    }

    @After public void limpar() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            for (Activity activity : new ArrayList<>(ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)))
                activity.finish();
        });
        Sessao.limpar(context);
    }

    private <T extends Activity> T esperar(Class<T> tipo) {
        AtomicReference<T> encontrada = new AtomicReference<>();
        long limite = SystemClock.uptimeMillis() + 15000;
        while (SystemClock.uptimeMillis() < limite) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED))
                    if (tipo.isInstance(activity)) encontrada.set(tipo.cast(activity));
            });
            if (encontrada.get() != null) return encontrada.get();
            SystemClock.sleep(100);
        }
        throw new AssertionError("Tela não abriu: " + tipo.getSimpleName());
    }

    private void preencherLogin(String email) {
        esperar(LoginActivity.class);
        onView(withId(R.id.edtEmail)).perform(replaceText(email));
        onView(withId(R.id.edtSenha)).perform(replaceText("12345678"));
        closeSoftKeyboard();
        onView(withId(R.id.btnEntrar)).perform(click());
    }

    @Test public void clienteSaiECorretorEntraPeloLoginComum() {
        try (ActivityScenario<PerfilActivity> perfil = ActivityScenario.launch(PerfilActivity.class)) {
            onView(withId(R.id.btnEntrar)).perform(click());
            preencherLogin("cliente@teste.com");
            esperar(PerfilActivity.class);
            assertEquals(Usuario.CLIENTE, Sessao.usuario(context).perfil);
            onView(withId(R.id.itemMeusContatos)).check(matches(isDisplayed()));
            onView(withId(R.id.itemPainelCorretor)).check(matches(not(isDisplayed())));
            onView(withId(R.id.btnSair)).perform(androidx.test.espresso.action.ViewActions.scrollTo(), click());
            onView(withId(android.R.id.button1)).perform(click());
            assertFalse(Sessao.logado(context));
            onView(withId(R.id.btnEntrar)).perform(click());
            preencherLogin("corretor@teste.com");
            esperar(PainelCorretorActivity.class);
            onView(withId(R.id.txtTituloTela)).check(matches(withText(R.string.painel_corretor_titulo)));
            onView(withId(R.id.btnPerfilCorretor)).perform(click());
            esperar(PerfilActivity.class);
            onView(withId(R.id.itemPainelCorretor)).check(matches(isDisplayed()));
            onView(withId(R.id.itemMeusContatos)).check(matches(not(isDisplayed())));
            onView(withId(R.id.itemMeusFavoritos)).check(matches(not(isDisplayed())));
            onView(withId(R.id.itemPainelCorretor)).perform(click());
            esperar(PainelCorretorActivity.class);
        }
    }

    @Test public void lancadorReabrePainelDaSessaoDeCorretor() throws Exception {
        entrarCorretor();
        Intent launcher = new Intent(context, HomeActivity.class).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try (ActivityScenario<HomeActivity> home = ActivityScenario.launch(launcher)) {
            esperar(PainelCorretorActivity.class);
            onView(withText(R.string.painel_corretor_visitas)).perform(click());
            onView(withId(R.id.btnAtualizarPainel)).check(matches(isDisplayed()));
            onView(withId(R.id.btnImoveisCorretor)).perform(click());
            esperar(SelecionarImovelActivity.class);
            onView(withId(R.id.txtTituloTela)).check(matches(withText(R.string.corretor_titulo)));
        }
    }

    @Test public void perfilAtrasadoDoClienteNaoSobrescreveCorretorNemRestauraLogout() {
        Usuario cliente = usuario(501, Usuario.CLIENTE);
        Usuario corretor = usuario(502, Usuario.CORRETOR);
        Sessao.salvar(context, "simulado-501", cliente);
        Sessao.salvar(context, "simulado-502", corretor);
        Sessao.atualizarUsuario(context, cliente);
        assertEquals(502, Sessao.usuario(context).id);
        assertEquals(Usuario.CORRETOR, Sessao.usuario(context).perfil);
        Sessao.limpar(context);
        Sessao.atualizarUsuario(context, corretor);
        assertNull(Sessao.usuario(context));
        assertFalse(Sessao.logado(context));
    }

    @Test public void clienteNaoPodeListarAtendimentosDoCorretor() throws Exception {
        Sessao.salvar(context, "simulado-501", usuario(501, Usuario.CLIENTE));
        CountDownLatch resposta = new CountDownLatch(1);
        AtomicReference<ApiException> erro = new AtomicReference<>();
        new AtendimentoRepository(context).listar(false, new Tarefas.Callback<java.util.List<AtendimentoCorretor>>() {
            @Override public void sucesso(java.util.List<AtendimentoCorretor> itens) { resposta.countDown(); }
            @Override public void erro(ApiException falha) { erro.set(falha); resposta.countDown(); }
        });
        assertTrue(resposta.await(10, TimeUnit.SECONDS));
        assertNotNull(erro.get());
        assertEquals(403, erro.get().getStatus());
    }

    @Test public void pedidoDoClienteApareceNoPainelECorretorConfirmaEConcluiVisita() throws Exception {
        entrarCorretor();
        long imovel = new ServidorSimulado(context).imoveisDoCorretor(Sessao.token(context)).get(0).id;
        new ContaRepository(context).sair();
        entrarConta("cliente@teste.com");
        java.util.Calendar amanha = java.util.Calendar.getInstance();
        amanha.add(java.util.Calendar.DAY_OF_MONTH, 1);
        String data = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(amanha.getTime());
        Visita pedido = new ServidorSimulado(context).solicitarVisita(Sessao.token(context), imovel, data,
                Visita.MANHA, "11900000000", null, "Pedido fictício para validar o painel");
        new ContaRepository(context).sair();
        try (ActivityScenario<LoginActivity> acesso = ActivityScenario.launch(LoginActivity.class)) {
            preencherLogin("corretor@teste.com");
            esperar(PainelCorretorActivity.class);
            String titulo = "Contato #" + pedido.id + " · Solicitação de visita";
            esperarTexto(titulo);
            atualizarCartao(titulo, "Em atendimento");
            esperarTexto("Em atendimento");
            onView(withText(R.string.painel_corretor_visitas)).perform(click());
            titulo = "Visita #" + pedido.id;
            esperarTexto(titulo);
            atualizarCartao(titulo, "Confirmada");
            esperarTexto("Confirmada · " + new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.ROOT).format(amanha.getTime()) + " · Manhã");
            atualizarCartao(titulo, "Concluída");
            esperarTexto("Concluída · " + new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.ROOT).format(amanha.getTime()) + " · Manhã");
            onView(withId(R.id.btnSair)).perform(click());
            onView(withId(android.R.id.button1)).perform(click());
            esperar(PerfilActivity.class);
            onView(withId(R.id.btnEntrar)).perform(click());
            preencherLogin("cliente@teste.com");
            esperar(PerfilActivity.class);
            onView(withId(R.id.itemMeusContatos)).perform(click());
            esperar(MeusContatosActivity.class);
            esperarTexto("Concluída");
        }
    }

    private void atualizarCartao(String titulo, String status) {
        org.hamcrest.Matcher<android.view.View> cartao = org.hamcrest.Matchers.allOf(
                isAssignableFrom(com.google.android.material.card.MaterialCardView.class), hasDescendant(withText(titulo)));
        onView(org.hamcrest.Matchers.allOf(withId(R.id.btnStatusAtendimento), isDescendantOfA(cartao))).perform(click());
        onView(withText(status)).perform(click());
        onView(withId(android.R.id.button1)).perform(click());
    }

    @Test public void cadastroNativoSalvaRascunhoSemPublicarEPermiteFotos() throws Exception {
        entrarCorretor();
        String titulo = "Casa de demonstração " + System.currentTimeMillis();
        try (ActivityScenario<CadastrarImovelActivity> tela = ActivityScenario.launch(CadastrarImovelActivity.class)) {
            onView(withId(R.id.btnEtapaSeguinte)).perform(click());
            onView(withId(R.id.txtEtapaCadastro)).check(matches(withText("Etapa 1 de 3")));
            preencherCampo(R.id.edtNomeProprietario, "Proprietária fictícia");
            preencherCampo(R.id.edtTelefoneProprietario, "11900000000");
            preencherCampo(R.id.edtTituloImovel, titulo);
            preencherCampo(R.id.edtDescricaoImovel, "Imóvel fictício para apresentação do cadastro nativo.");
            onView(withId(R.id.btnEtapaSeguinte)).perform(click());
            preencherCampo(R.id.edtPrecoImovel, "480000"); preencherCampo(R.id.edtAreaImovel, "120");
            preencherCampo(R.id.edtQuartosImovel, "3"); preencherCampo(R.id.edtBanheirosImovel, "2"); preencherCampo(R.id.edtVagasImovel, "2");
            onView(withId(R.id.btnEtapaSeguinte)).perform(click());
            preencherCampo(R.id.edtCepImovel, "06400000"); preencherCampo(R.id.edtUfImovel, "SP");
            preencherCampo(R.id.edtCidadeImovel, "Barueri"); preencherCampo(R.id.edtBairroImovel, "Centro");
            preencherCampo(R.id.edtRuaImovel, "Rua de demonstração"); preencherCampo(R.id.edtNumeroImovel, "120");
            onView(withId(R.id.btnEtapaAnterior)).perform(click());
            onView(withId(R.id.edtPrecoImovel)).check(matches(withText("480000")));
            onView(withId(R.id.btnEtapaSeguinte)).perform(click());
            onView(withId(R.id.btnEtapaSeguinte)).perform(click());
            long limite = SystemClock.uptimeMillis() + 15000;
            boolean cadastrado = false;
            while (SystemClock.uptimeMillis() < limite) {
                try { onView(withText(R.string.imovel_cadastro_sucesso)).check(matches(isDisplayed())); cadastrado = true; break; }
                catch (androidx.test.espresso.NoMatchingViewException e) { SystemClock.sleep(100); }
            }
            assertTrue("Diálogo de cadastro não abriu", cadastrado);
            Imovel criado = new ServidorSimulado(context).imoveisDoCorretor(Sessao.token(context)).stream()
                    .filter(i -> titulo.equals(i.titulo)).findFirst().orElseThrow(AssertionError::new);
            assertEquals("RASCUNHO", criado.status);
            assertTrue(new ServidorSimulado(context).imoveis().stream().noneMatch(i -> i.id == criado.id));
            onView(withText(R.string.imovel_cadastro_adicionar_fotos)).perform(click());
            esperar(FotosImovelActivity.class);
            esperarTexto(titulo);
            java.io.File foto = new java.io.File(context.getCacheDir(), "teste-cadastro.jpg");
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(40, 40, android.graphics.Bitmap.Config.ARGB_8888);
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(foto)) { bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out); }
            new ServidorSimulado(context).enviarFoto(Sessao.token(context), criado.id, foto, null);
            assertEquals(1, new ServidorSimulado(context).imovel(criado.id).fotos.size());
            new ContaRepository(context).sair(); entrarConta("cliente@teste.com");
            try { new ServidorSimulado(context).imovel(criado.id); fail("Cliente não pode ler rascunho"); }
            catch (ApiException e) { assertEquals(404, e.getStatus()); }
        }
    }

    private void preencherCampo(int id, String texto) {
        onView(withId(id)).perform(androidx.test.espresso.action.ViewActions.scrollTo(), replaceText(texto));
        closeSoftKeyboard();
    }

    /** Opcional: recebe credenciais locais pelo runner, sem gravá-las no código ou no relatório. */
    @Test public void painelComApiAws() throws Exception {
        android.os.Bundle argumentos = InstrumentationRegistry.getArguments();
        org.junit.Assume.assumeTrue(argumentos.containsKey("awsEmail") && argumentos.containsKey("awsSenha"));
        Preferencias.setModoDemonstracao(context, false);
        try (ActivityScenario<LoginActivity> acesso = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.edtEmail)).perform(replaceText(argumentos.getString("awsEmail")));
            onView(withId(R.id.edtSenha)).perform(replaceText(argumentos.getString("awsSenha")));
            closeSoftKeyboard();
            onView(withId(R.id.btnEntrar)).perform(click());
            esperar(PainelCorretorActivity.class);
            assertEquals(Usuario.CORRETOR, Sessao.usuario(context).perfil);
            int contatos = new Api(context).todasPaginas(ApiRotas.LEADS).length();
            int visitas = new Api(context).todasPaginas(ApiRotas.VISITAS).length();
            esperarLista(contatos);
            onView(withId(R.id.txtTituloTela)).check(matches(withText(R.string.painel_corretor_titulo)));
            onView(withText(R.string.painel_corretor_visitas)).perform(click());
            esperarLista(visitas);
            onView(withId(R.id.btnPerfilCorretor)).perform(click());
            esperar(PerfilActivity.class);
            onView(withId(R.id.itemPainelCorretor)).check(matches(isDisplayed()));
            onView(withId(R.id.itemMeusContatos)).check(matches(not(isDisplayed())));
            onView(withId(R.id.itemPainelCorretor)).perform(click());
            esperar(PainelCorretorActivity.class);
            esperarLista(visitas);
            android.graphics.Bitmap captura = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
            try (java.io.FileOutputStream arquivo = new java.io.FileOutputStream(new java.io.File(
                    context.getExternalFilesDir(null), "painel-corretor-aws.png"))) {
                captura.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, arquivo);
            }
            System.out.println("AWS: painel do corretor validado; contatos=" + contatos + "; visitas=" + visitas);
        } finally {
            String refresh = Sessao.refresh(context);
            if (refresh != null) new Api(context).post("/api/v1/auth/logout", new org.json.JSONObject().put("refreshToken", refresh));
            Sessao.limpar(context);
        }
    }

    private void esperarLista(int quantidade) {
        long limite = SystemClock.uptimeMillis() + 20000;
        java.util.concurrent.atomic.AtomicBoolean pronta = new java.util.concurrent.atomic.AtomicBoolean();
        while (SystemClock.uptimeMillis() < limite) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
                    androidx.recyclerview.widget.RecyclerView lista = activity.findViewById(R.id.rvAtendimentos);
                    android.view.View progresso = activity.findViewById(R.id.prgEstado);
                    if (lista != null && lista.getAdapter().getItemCount() == quantidade
                            && progresso != null && !progresso.isShown()) pronta.set(true);
                }
            });
            if (pronta.get()) return;
            SystemClock.sleep(100);
        }
        throw new AssertionError("A lista do painel não carregou " + quantidade + " registros");
    }

    private void esperarTexto(String texto) {
        long limite = SystemClock.uptimeMillis() + 15000;
        java.util.concurrent.atomic.AtomicBoolean achou = new java.util.concurrent.atomic.AtomicBoolean();
        while (SystemClock.uptimeMillis() < limite) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
                    ArrayList<android.view.View> views = new ArrayList<>();
                    activity.getWindow().getDecorView().findViewsWithText(views, texto, android.view.View.FIND_VIEWS_WITH_TEXT);
                    for (android.view.View view : views)
                        if (view.isShown() && view instanceof android.widget.TextView
                                && texto.contentEquals(((android.widget.TextView) view).getText())) achou.set(true);
                }
            });
            if (achou.get()) return;
            SystemClock.sleep(100);
        }
        throw new AssertionError("Texto não apareceu: " + texto);
    }

    private void entrarCorretor() throws Exception {
        entrarConta("corretor@teste.com");
    }

    private void entrarConta(String email) throws Exception {
        CountDownLatch resposta = new CountDownLatch(1);
        AtomicReference<ApiException> erro = new AtomicReference<>();
        new ContaRepository(context).entrar(email, "12345678", null, new Tarefas.Callback<Usuario>() {
            @Override public void sucesso(Usuario usuario) { resposta.countDown(); }
            @Override public void erro(ApiException falha) { erro.set(falha); resposta.countDown(); }
        });
        assertTrue(resposta.await(10, TimeUnit.SECONDS));
        if (erro.get() != null) throw erro.get();
    }

    private Usuario usuario(long id, String papel) {
        Usuario usuario = new Usuario();
        usuario.id = id; usuario.nome = "Conta fictícia"; usuario.email = "qa@example.test"; usuario.perfil = papel;
        return usuario;
    }
}
