package br.com.talisma.imoveis;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.math.BigDecimal;
import java.util.*;
import br.com.talisma.imoveis.dados.*;
import br.com.talisma.imoveis.util.Tarefas;

/** Formulário em três etapas; cria rascunho, sujeito à aprovação antes de entrar na vitrine. */
public class CadastrarImovelActivity extends AppCompatActivity {
    private final Map<Integer, TextInputEditText> campos = new LinkedHashMap<>();
    private final List<LinearLayout> etapas = new ArrayList<>();
    private LinearLayout raiz, proprietarioNovo;
    private TextView progresso, erro;
    private ScrollView rolagem;
    private Spinner proprietarios, tipo, finalidade;
    private MaterialButton anterior, proximo;
    private GestaoRepository repository;
    private int etapa;
    private long usuarioId, proprietarioCriado;
    private boolean ocupado;

    @Override protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        if (!SelecionarImovelActivity.sessaoDeCorretor(this)) { finish(); return; }
        usuarioId = Sessao.usuario(this).id;
        repository = new GestaoRepository(this);
        if (salvo != null) { etapa = salvo.getInt("etapa"); proprietarioCriado = salvo.getLong("proprietarioCriado"); }
        EdgeToEdge.enable(this);
        raiz = new LinearLayout(this);
        raiz.setId(R.id.main); raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(getColor(R.color.branco));
        setContentView(raiz);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom); return insets;
        });
        View topo = getLayoutInflater().inflate(R.layout.barra_topo_corretor, raiz, false);
        raiz.addView(topo);
        ((TextView) topo.findViewById(R.id.txtTituloTela)).setText(R.string.imovel_cadastro_titulo);
        topo.findViewById(R.id.btnSair).setVisibility(View.GONE);
        topo.findViewById(R.id.btnVoltar).setOnClickListener(v -> finish());
        progresso = texto(R.string.imovel_cadastro_titulo, 16);
        progresso.setId(R.id.txtEtapaCadastro);
        raiz.addView(progresso);
        rolagem = new ScrollView(this);
        rolagem.setId(R.id.scrollCadastroImovel); rolagem.setFillViewport(true);
        raiz.addView(rolagem, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout conteudo = coluna(); rolagem.addView(conteudo);
        for (int i = 0; i < 3; i++) { LinearLayout pagina = coluna(); etapas.add(pagina); conteudo.addView(pagina); }
        LinearLayout um = etapas.get(0), dois = etapas.get(1), tres = etapas.get(2);
        um.addView(texto(R.string.imovel_proprietario, 15));
        proprietarios = seletor(um, R.id.spProprietario, new String[]{getString(R.string.imovel_proprietario_novo)});
        proprietarioNovo = coluna(); um.addView(proprietarioNovo);
        campo(proprietarioNovo, R.id.edtNomeProprietario, R.string.imovel_proprietario_nome, InputType.TYPE_CLASS_TEXT, 160);
        campo(proprietarioNovo, R.id.edtTelefoneProprietario, R.string.imovel_proprietario_telefone, InputType.TYPE_CLASS_PHONE, 20);
        proprietarios.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                proprietarioNovo.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) { }
        });
        campo(um, R.id.edtTituloImovel, R.string.imovel_campo_titulo, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 180);
        campo(um, R.id.edtDescricaoImovel, R.string.imovel_campo_descricao, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, 10000);
        dois.addView(texto(R.string.imovel_campo_tipo, 15));
        tipo = seletor(dois, R.id.spTipoImovel, getResources().getStringArray(R.array.imovel_tipos));
        dois.addView(texto(R.string.imovel_campo_finalidade, 15));
        finalidade = seletor(dois, R.id.spFinalidadeImovel, getResources().getStringArray(R.array.imovel_finalidades));
        int decimal = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
        campo(dois, R.id.edtPrecoImovel, R.string.imovel_campo_preco, decimal, 16);
        campo(dois, R.id.edtAreaImovel, R.string.imovel_campo_area, decimal, 13);
        campo(dois, R.id.edtQuartosImovel, R.string.imovel_campo_quartos, InputType.TYPE_CLASS_NUMBER, 3);
        campo(dois, R.id.edtBanheirosImovel, R.string.imovel_campo_banheiros, InputType.TYPE_CLASS_NUMBER, 3);
        campo(dois, R.id.edtVagasImovel, R.string.imovel_campo_vagas, InputType.TYPE_CLASS_NUMBER, 3);
        campo(tres, R.id.edtCepImovel, R.string.imovel_campo_cep, InputType.TYPE_CLASS_NUMBER, 8);
        campo(tres, R.id.edtUfImovel, R.string.imovel_campo_uf, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS, 2);
        campo(tres, R.id.edtCidadeImovel, R.string.imovel_campo_cidade, InputType.TYPE_CLASS_TEXT, 120);
        campo(tres, R.id.edtBairroImovel, R.string.imovel_campo_bairro, InputType.TYPE_CLASS_TEXT, 120);
        campo(tres, R.id.edtRuaImovel, R.string.imovel_campo_rua, InputType.TYPE_CLASS_TEXT, 200);
        campo(tres, R.id.edtNumeroImovel, R.string.imovel_campo_numero, InputType.TYPE_CLASS_TEXT, 20);
        tres.addView(texto(R.string.imovel_cadastro_aviso, 13));
        erro = texto(R.string.imovel_cadastro_titulo, 14); erro.setId(R.id.txtErroCadastroImovel);
        erro.setTextColor(getColor(R.color.erro)); erro.setVisibility(View.GONE); raiz.addView(erro);
        LinearLayout acoes = new LinearLayout(this); acoes.setPadding(dp(16), dp(4), dp(16), dp(12)); raiz.addView(acoes);
        anterior = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        anterior.setId(R.id.btnEtapaAnterior); anterior.setText(R.string.imovel_cadastro_anterior);
        acoes.addView(anterior, new LinearLayout.LayoutParams(0, -2, 1));
        proximo = new MaterialButton(this); proximo.setId(R.id.btnEtapaSeguinte);
        proximo.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.borgonha)));
        acoes.addView(proximo, new LinearLayout.LayoutParams(0, -2, 1));
        anterior.setOnClickListener(v -> { if (!ocupado && etapa > 0) { etapa--; mostrar(); } });
        proximo.setOnClickListener(v -> avancar());
        mostrar();
        repository.proprietarios(new Tarefas.Callback<List<GestaoRepository.Proprietario>>() {
            @Override public void sucesso(List<GestaoRepository.Proprietario> itens) {
                if (!contaAtual()) return;
                ArrayList<GestaoRepository.Proprietario> opcoes = new ArrayList<>();
                opcoes.add(new GestaoRepository.Proprietario(0, getString(R.string.imovel_proprietario_novo)));
                opcoes.addAll(itens);
                proprietarios.setAdapter(new ArrayAdapter<>(CadastrarImovelActivity.this, android.R.layout.simple_spinner_dropdown_item, opcoes));
                long selecionado = salvo == null ? 0 : salvo.getLong("proprietarioSelecionado");
                for (int i = 0; i < opcoes.size(); i++) if (opcoes.get(i).id == selecionado) proprietarios.setSelection(i);
            }
            @Override public void erro(ApiException falha) { if (contaAtual()) mostrarErro(falha); }
        });
    }

    private int dp(int valor) { return Math.round(valor * getResources().getDisplayMetrics().density); }
    private LinearLayout coluna() {
        LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, -2)); return v;
    }
    private TextView texto(int recurso, int tamanho) {
        TextView v = new TextView(this); v.setText(recurso); v.setTextSize(tamanho);
        v.setTextColor(getColor(R.color.texto)); v.setPadding(dp(20), dp(8), dp(20), dp(4)); return v;
    }
    private Spinner seletor(LinearLayout pai, int id, String[] opcoes) {
        Spinner v = new Spinner(this); v.setId(id); v.setMinimumHeight(dp(48));
        v.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opcoes));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(dp(16), 0, dp(16), dp(4));
        pai.addView(v, p); return v;
    }
    private void campo(LinearLayout pai, int id, int rotulo, int entrada, int maximo) {
        TextInputLayout grupo = new TextInputLayout(this); grupo.setHint(getString(rotulo));
        TextInputEditText v = new TextInputEditText(grupo.getContext()); v.setId(id); v.setInputType(entrada);
        v.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(maximo)});
        grupo.addView(v, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(dp(20), dp(5), dp(20), dp(5));
        pai.addView(grupo, p); campos.put(id, v);
    }
    private String valor(int id) { return String.valueOf(campos.get(id).getText()).trim(); }
    private void mostrar() {
        for (int i = 0; i < etapas.size(); i++) etapas.get(i).setVisibility(i == etapa ? View.VISIBLE : View.GONE);
        progresso.setText(getString(R.string.imovel_cadastro_etapa, etapa + 1));
        anterior.setEnabled(etapa > 0 && !ocupado); proximo.setEnabled(!ocupado);
        proximo.setText(ocupado ? R.string.imovel_cadastro_salvando : etapa == 2 ? R.string.imovel_cadastro_salvar : R.string.imovel_cadastro_continuar);
        rolagem.post(() -> rolagem.scrollTo(0, 0));
    }
    private boolean obrigatorio(int id) {
        if (!valor(id).isEmpty()) return true;
        campos.get(id).setError(getString(R.string.imovel_campo_obrigatorio)); campos.get(id).requestFocus(); return false;
    }
    private BigDecimal numero(int id, int inteiros) {
        try {
            BigDecimal n = new BigDecimal(valor(id).replace(',', '.'));
            if (n.signum() <= 0 || Math.max(n.scale(), 0) > 2 || n.precision() - n.scale() > inteiros) throw new NumberFormatException();
            return n;
        } catch (NumberFormatException e) { campos.get(id).setError(getString(R.string.imovel_numero_invalido)); campos.get(id).requestFocus(); return null; }
    }
    private long selecionado() {
        Object item = proprietarios.getSelectedItem();
        return item instanceof GestaoRepository.Proprietario ? ((GestaoRepository.Proprietario) item).id : 0;
    }
    private boolean validar() {
        if (etapa == 0) {
            if (selecionado() == 0 && (!obrigatorio(R.id.edtNomeProprietario) || !obrigatorio(R.id.edtTelefoneProprietario))) return false;
            if (selecionado() == 0 && !valor(R.id.edtTelefoneProprietario).matches("[0-9+() -]{8,20}")) {
                campos.get(R.id.edtTelefoneProprietario).setError(getString(R.string.imovel_telefone_invalido)); return false;
            }
            return obrigatorio(R.id.edtTituloImovel) && obrigatorio(R.id.edtDescricaoImovel);
        }
        if (etapa == 1) {
            if (numero(R.id.edtPrecoImovel, 13) == null || numero(R.id.edtAreaImovel, 10) == null) return false;
            return obrigatorio(R.id.edtQuartosImovel) && obrigatorio(R.id.edtBanheirosImovel) && obrigatorio(R.id.edtVagasImovel);
        }
        for (int id : new int[]{R.id.edtCepImovel, R.id.edtUfImovel, R.id.edtCidadeImovel, R.id.edtBairroImovel, R.id.edtRuaImovel, R.id.edtNumeroImovel}) if (!obrigatorio(id)) return false;
        if (!valor(R.id.edtCepImovel).matches("[0-9]{8}")) { campos.get(R.id.edtCepImovel).setError(getString(R.string.imovel_cep_invalido)); return false; }
        if (!valor(R.id.edtUfImovel).toUpperCase(Locale.ROOT).matches("[A-Z]{2}")) { campos.get(R.id.edtUfImovel).setError(getString(R.string.imovel_uf_invalida)); return false; }
        return true;
    }
    private void avancar() {
        if (ocupado || !validar() || !contaAtual()) return;
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(raiz.getWindowToken(), 0);
        erro.setVisibility(View.GONE);
        if (etapa < 2) { etapa++; mostrar(); return; }
        ocupado = true; mostrar();
        long dono = selecionado();
        if (dono > 0 || proprietarioCriado > 0) { salvar(dono > 0 ? dono : proprietarioCriado); return; }
        repository.criarProprietario(valor(R.id.edtNomeProprietario), valor(R.id.edtTelefoneProprietario), new Tarefas.Callback<Long>() {
            @Override public void sucesso(Long id) { if (contaAtual()) { proprietarioCriado = id; salvar(id); } }
            @Override public void erro(ApiException falha) { mostrarErro(falha); }
        });
    }
    private void salvar(long dono) {
        if (!contaAtual()) return;
        JSONObject dados = new JSONObject();
        try {
            dados.put("proprietarioId", dono).put("titulo", valor(R.id.edtTituloImovel)).put("descricao", valor(R.id.edtDescricaoImovel));
            dados.put("tipo", new String[]{"CASA", "APARTAMENTO", "TERRENO"}[tipo.getSelectedItemPosition()]);
            dados.put("ofertas", new JSONArray().put(new JSONObject().put("finalidade", finalidade.getSelectedItemPosition() == 0 ? "VENDA" : "LOCACAO").put("preco", numero(R.id.edtPrecoImovel, 13))));
            dados.put("areaTotal", numero(R.id.edtAreaImovel, 10));
            dados.put("quartos", Integer.parseInt(valor(R.id.edtQuartosImovel))).put("banheiros", Integer.parseInt(valor(R.id.edtBanheirosImovel))).put("vagas", Integer.parseInt(valor(R.id.edtVagasImovel)));
            dados.put("cep", valor(R.id.edtCepImovel)).put("uf", valor(R.id.edtUfImovel).toUpperCase(Locale.ROOT));
            dados.put("cidade", valor(R.id.edtCidadeImovel)).put("bairro", valor(R.id.edtBairroImovel)).put("logradouro", valor(R.id.edtRuaImovel)).put("numero", valor(R.id.edtNumeroImovel));
        } catch (JSONException | NumberFormatException e) { mostrarErro(new ApiException(400, getString(R.string.imovel_numero_invalido))); return; }
        repository.cadastrar(dados, new Tarefas.Callback<Imovel>() {
            @Override public void sucesso(Imovel imovel) {
                if (!contaAtual()) return;
                new MaterialAlertDialogBuilder(CadastrarImovelActivity.this).setTitle(R.string.imovel_cadastro_sucesso)
                        .setMessage(R.string.imovel_cadastro_aviso).setCancelable(false)
                        .setPositiveButton(R.string.imovel_cadastro_adicionar_fotos, (d, w) -> { startActivity(FotosImovelActivity.intent(CadastrarImovelActivity.this, imovel)); finish(); })
                        .setNegativeButton(R.string.imovel_cadastro_voltar_lista, (d, w) -> finish()).show();
            }
            @Override public void erro(ApiException falha) { mostrarErro(falha); }
        });
    }
    private boolean contaAtual() {
        Usuario usuario = Sessao.usuario(this);
        return !isFinishing() && !isDestroyed() && Sessao.logado(this) && usuario != null && usuario.id == usuarioId && usuario.isCorretor();
    }
    private void mostrarErro(ApiException falha) {
        if (!contaAtual()) { finish(); return; }
        ocupado = false; mostrar(); erro.setText(falha.mensagemParaUsuario(this)); erro.setVisibility(View.VISIBLE);
    }
    @Override protected void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado); estado.putInt("etapa", etapa);
        estado.putLong("proprietarioCriado", proprietarioCriado); estado.putLong("proprietarioSelecionado", selecionado());
    }
}
