package br.com.talisma.imoveis;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import java.util.Collections;
import java.util.List;

import br.com.talisma.imoveis.dados.ApiException;
import br.com.talisma.imoveis.dados.AtendimentoCorretor;
import br.com.talisma.imoveis.dados.AtendimentoRepository;
import br.com.talisma.imoveis.dados.ContaRepository;
import br.com.talisma.imoveis.dados.Sessao;
import br.com.talisma.imoveis.dados.Usuario;
import br.com.talisma.imoveis.util.EstadoTela;
import br.com.talisma.imoveis.util.Tarefas;

/** Entrada persistente do corretor: seus contatos, visitas e gestão das fotos dos imóveis. */
public class PainelCorretorActivity extends AppCompatActivity implements AtendimentoCorretorAdapter.Ouvinte {
    private AtendimentoRepository repository;
    private AtendimentoCorretorAdapter adapter;
    private View estado;
    private boolean visitas;
    private int geracao;
    private boolean solicitandoLogin;

    private final ActivityResultLauncher<Intent> login = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                solicitandoLogin = false;
                if (resultado.getResultCode() != RESULT_OK || !SelecionarImovelActivity.sessaoDeCorretor(this)) finish();
                else carregar();
            });

    public static Intent intent(Context context) {
        return new Intent(context, PainelCorretorActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_painel_corretor);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });
        repository = new AtendimentoRepository(this);
        ((TextView) findViewById(R.id.txtTituloTela)).setText(R.string.painel_corretor_titulo);
        findViewById(R.id.btnVoltar).setVisibility(View.GONE);
        findViewById(R.id.btnSair).setOnClickListener(view -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.corretor_sair_titulo).setNegativeButton(R.string.acao_cancelar, null)
                .setPositiveButton(R.string.corretor_sair, (dialog, which) -> {
                    new ContaRepository(this).sair();
                    startActivity(new Intent(this, PerfilActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                    finish();
                }).show());
        findViewById(R.id.btnImoveisCorretor).setOnClickListener(view -> startActivity(SelecionarImovelActivity.intent(this)));
        findViewById(R.id.btnPerfilCorretor).setOnClickListener(view -> startActivity(new Intent(this, PerfilActivity.class)));
        findViewById(R.id.btnAtualizarPainel).setOnClickListener(view -> carregar());
        adapter = new AtendimentoCorretorAdapter(this);
        RecyclerView lista = findViewById(R.id.rvAtendimentos);
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adapter);
        estado = findViewById(R.id.estadoTela);
        EstadoTela.aoTentarNovamente(estado, this::carregar);
        visitas = salvo != null && salvo.getBoolean("visitas");
        TabLayout abas = findViewById(R.id.abasAtendimentos);
        abas.selectTab(abas.getTabAt(visitas ? 1 : 0));
        abas.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { visitas = tab.getPosition() == 1; carregar(); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (!solicitandoLogin) carregar();
    }

    @Override protected void onStop() {
        geracao++; // Descarta respostas de telas anteriores ou de outra conta.
        super.onStop();
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean("visitas", visitas);
    }

    private void pedirLogin() {
        if (solicitandoLogin) return;
        solicitandoLogin = true;
        adapter.substituir(Collections.emptyList());
        login.launch(LoginActivity.intent(this, Usuario.CORRETOR).putExtra(LoginActivity.EXTRA_ABRIR_AREA_CORRETOR, false));
    }

    private void carregar() {
        if (!SelecionarImovelActivity.sessaoDeCorretor(this)) { pedirLogin(); return; }
        Usuario usuario = Sessao.usuario(this);
        ((TextView) findViewById(R.id.txtSaudacao)).setText(getString(R.string.corretor_ola, usuario.nome));
        int requisicao = ++geracao;
        adapter.substituir(Collections.emptyList());
        EstadoTela.mostrar(estado, EstadoTela.Tipo.CARREGANDO, null);
        repository.listar(visitas, new Tarefas.Callback<List<AtendimentoCorretor>>() {
            private boolean atual() {
                Usuario atual = Sessao.usuario(PainelCorretorActivity.this);
                return !isFinishing() && !isDestroyed() && geracao == requisicao
                        && atual != null && atual.id == usuario.id && atual.isCorretor();
            }
            @Override public void sucesso(List<AtendimentoCorretor> itens) {
                if (!atual()) return;
                adapter.substituir(itens);
                if (itens.isEmpty()) EstadoTela.mostrar(estado, EstadoTela.Tipo.VAZIO,
                        getString(visitas ? R.string.painel_corretor_sem_visitas : R.string.painel_corretor_sem_contatos));
                else EstadoTela.esconder(estado);
            }
            @Override public void erro(ApiException erro) {
                if (geracao != requisicao || isFinishing() || isDestroyed()) return;
                if (erro.isSessaoExpirada()) { pedirLogin(); return; }
                EstadoTela.mostrar(estado, erro.isSemConexao() ? EstadoTela.Tipo.OFFLINE : EstadoTela.Tipo.ERRO,
                        erro.mensagemParaUsuario(PainelCorretorActivity.this));
            }
        });
    }

    @Override public void abrirImovel(AtendimentoCorretor item) {
        startActivity(DetalheImovelActivity.intent(this, item.imovelId));
    }

    @Override public void atualizar(AtendimentoCorretor item) {
        String[] valores = AtendimentoCorretorAdapter.statusDisponiveis(item);
        String[] nomes = new String[valores.length];
        for (int i = 0; i < valores.length; i++) nomes[i] = AtendimentoCorretorAdapter.nomeStatus(this, valores[i]);
        new MaterialAlertDialogBuilder(this).setTitle(R.string.painel_corretor_status)
                .setItems(nomes, (dialog, escolha) -> new MaterialAlertDialogBuilder(this)
                        .setMessage(getString(R.string.painel_corretor_confirmar_status, nomes[escolha]))
                        .setNegativeButton(R.string.acao_cancelar, null)
                        .setPositiveButton(R.string.acao_ok, (confirmacao, which) -> salvar(item, valores[escolha])).show())
                .show();
    }

    private void salvar(AtendimentoCorretor item, String status) {
        EstadoTela.mostrar(estado, EstadoTela.Tipo.CARREGANDO, null);
        repository.atualizar(item, status, new Tarefas.Callback<Void>() {
            @Override public void sucesso(Void ignored) { if (!isDestroyed()) carregar(); }
            @Override public void erro(ApiException erro) {
                if (isFinishing() || isDestroyed()) return;
                if (erro.isSessaoExpirada()) pedirLogin();
                else {
                    EstadoTela.esconder(estado);
                    Snackbar.make(findViewById(R.id.main), erro.mensagemParaUsuario(PainelCorretorActivity.this), Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }
}
