package br.com.talisma.imoveis.dados;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.talisma.imoveis.util.Tarefas;

/** A API aplica o vínculo com o corretor; não busca atendimentos de outros usuários. */
public class AtendimentoRepository {
    private final Context context;

    public AtendimentoRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public void listar(boolean visitas, Tarefas.Callback<List<AtendimentoCorretor>> callback) {
        Usuario usuario = Sessao.usuario(context);
        Tarefas.executar(() -> {
            exigirCorretor(usuario);
            List<AtendimentoCorretor> itens = new ArrayList<>();
            if (Preferencias.modoDemonstracao(context)) {
                for (Visita visita : new ServidorSimulado(context).visitasDoCorretor(Sessao.token(context))) {
                    JSONObject lead = new JSONObject();
                    try {
                        lead.put("id", visita.id).put("imovelId", visita.imovelId)
                                .put("assunto", "Solicitação de visita").put("mensagem", visita.mensagem)
                                .put("telefone", visita.telefone).put("status", context.getSharedPreferences(
                                        "atendimentos_demo", Context.MODE_PRIVATE).getString("lead_" + visita.id, "NOVO"));
                        JSONObject pedido = visita.paraJson().put("dataPreferida", visita.data);
                        itens.add(visitas ? AtendimentoCorretor.visita(pedido, lead) : AtendimentoCorretor.contato(lead));
                    } catch (JSONException e) { throw new ApiException(500, null, e); }
                }
                return itens;
            }
            Api api = new Api(context, usuario.id);
            JSONArray leads = api.todasPaginas(ApiRotas.LEADS);
            try {
                if (!visitas) {
                    for (int i = 0; i < leads.length(); i++) itens.add(AtendimentoCorretor.contato(leads.getJSONObject(i)));
                } else {
                    Map<Long, JSONObject> porId = new HashMap<>();
                    for (int i = 0; i < leads.length(); i++) {
                        JSONObject lead = leads.getJSONObject(i);
                        porId.put(lead.getLong("id"), lead);
                    }
                    JSONArray pedidos = api.todasPaginas(ApiRotas.VISITAS);
                    for (int i = 0; i < pedidos.length(); i++) {
                        JSONObject pedido = pedidos.getJSONObject(i);
                        itens.add(AtendimentoCorretor.visita(pedido, porId.get(pedido.getLong("leadId"))));
                    }
                }
            } catch (JSONException e) { throw new ApiException(500, null, e); }
            return itens;
        }, callback);
    }

    public void atualizar(AtendimentoCorretor item, String status, Tarefas.Callback<Void> callback) {
        Usuario usuario = Sessao.usuario(context);
        Tarefas.executar(() -> {
            exigirCorretor(usuario);
            if (Preferencias.modoDemonstracao(context)) {
                ServidorSimulado servidor = new ServidorSimulado(context);
                if (item.visita) servidor.atualizarVisitaDoCorretor(Sessao.token(context), item.id, status);
                else {
                    boolean pertence = false;
                    for (Visita visita : servidor.visitasDoCorretor(Sessao.token(context))) {
                        if (visita.id == item.id) pertence = true;
                    }
                    if (!pertence) throw new ApiException(404, "Contato não encontrado");
                    context.getSharedPreferences("atendimentos_demo", Context.MODE_PRIVATE).edit()
                            .putString("lead_" + item.id, status).apply();
                }
            } else {
                JSONObject corpo = new JSONObject();
                try { corpo.put("status", status); } catch (JSONException e) { throw new ApiException(500, null, e); }
                new Api(context, usuario.id).patch((item.visita ? ApiRotas.VISITAS : ApiRotas.LEADS)
                        + "/" + item.id + "/status", corpo);
            }
            return null;
        }, callback);
    }

    private void exigirCorretor(Usuario esperado) throws ApiException {
        Usuario atual = Sessao.usuario(context);
        if (esperado == null || atual == null || !Sessao.logado(context) || esperado.id != atual.id)
            throw ApiException.sessaoExpirada(null);
        if (!atual.isCorretor()) throw new ApiException(403, "Acesso restrito ao corretor");
    }
}
