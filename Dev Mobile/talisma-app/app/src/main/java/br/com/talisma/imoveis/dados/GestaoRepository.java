package br.com.talisma.imoveis.dados;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import br.com.talisma.imoveis.util.Tarefas;

/** Cadastro nativo: usa as mesmas rotas e o estado RASCUNHO do painel web. */
public class GestaoRepository {
    public static class Proprietario {
        public final long id;
        public final String nome;
        public Proprietario(long id, String nome) { this.id = id; this.nome = nome; }
        @Override public String toString() { return nome; }
    }
    private final Context context;
    public GestaoRepository(Context context) { this.context = context.getApplicationContext(); }

    private Usuario corretor() throws ApiException {
        Usuario usuario = Sessao.usuario(context);
        if (!Sessao.logado(context)) throw new ApiException(401, null);
        if (usuario == null || !usuario.isCorretor()) throw new ApiException(403, null);
        return usuario;
    }

    public void proprietarios(Tarefas.Callback<List<Proprietario>> callback) {
        Tarefas.executar(() -> {
            Usuario usuario = corretor();
            List<Proprietario> itens = new ArrayList<>();
            if (Preferencias.modoDemonstracao(context)) return itens;
            JSONArray lista = new Api(context, usuario.id).todasPaginas("/api/v1/gestao/proprietarios");
            try {
                for (int i = 0; i < lista.length(); i++) {
                    JSONObject item = lista.getJSONObject(i);
                    itens.add(new Proprietario(item.getLong("id"), item.getString("nome")));
                }
                return itens;
            } catch (JSONException e) { throw new ApiException(500, null, e); }
        }, callback);
    }

    public void criarProprietario(String nome, String telefone, Tarefas.Callback<Long> callback) {
        Tarefas.executar(() -> {
            Usuario usuario = corretor();
            if (Preferencias.modoDemonstracao(context)) return usuario.id;
            try {
                return Api.objeto(new Api(context, usuario.id).post("/api/v1/gestao/proprietarios",
                        new JSONObject().put("nome", nome).put("telefone", telefone))).getLong("id");
            } catch (JSONException e) { throw new ApiException(500, null, e); }
        }, callback);
    }

    public void cadastrar(JSONObject dados, Tarefas.Callback<Imovel> callback) {
        Tarefas.executar(() -> {
            Usuario usuario = corretor();
            try {
                if (Preferencias.modoDemonstracao(context)) {
                    JSONObject item = new JSONObject(dados.toString());
                    item.put("id", System.currentTimeMillis());
                    item.put("corretorId", usuario.id);
                    item.put("status", "RASCUNHO");
                    item.put("endereco", dados.getString("logradouro") + ", " + dados.getString("numero"));
                    item.put("fotos", new JSONArray());
                    synchronized (GestaoRepository.class) {
                        JSONArray lista = rascunhos(context);
                        lista.put(item);
                        context.getSharedPreferences("gestao_demo", Context.MODE_PRIVATE).edit()
                                .putString("rascunhos", lista.toString()).commit();
                    }
                    return Imovel.deJson(item);
                }
                return Imovel.deJson(Api.objeto(new Api(context, usuario.id).post(ApiRotas.IMOVEIS_CORRETOR, dados)));
            } catch (JSONException e) { throw new ApiException(500, null, e); }
        }, callback);
    }

    static JSONArray rascunhos(Context context) throws JSONException {
        return new JSONArray(context.getSharedPreferences("gestao_demo", Context.MODE_PRIVATE).getString("rascunhos", "[]"));
    }

    static List<Imovel> rascunhosDoCorretor(Context context) throws ApiException {
        List<Imovel> itens = new ArrayList<>();
        Usuario usuario = Sessao.usuario(context);
        if (usuario == null || !usuario.isCorretor()) return itens;
        try {
            JSONArray lista = rascunhos(context);
            for (int i = lista.length() - 1; i >= 0; i--) {
                Imovel item = Imovel.deJson(lista.getJSONObject(i));
                if (item.corretorId == usuario.id) itens.add(item);
            }
            return itens;
        } catch (JSONException e) { throw new ApiException(500, null, e); }
    }
}
