package br.com.talisma.imoveis.dados;

import org.json.JSONObject;

/** Dados necessários para acompanhar um contato ou uma visita, sem guardar dados do cliente em disco. */
public class AtendimentoCorretor {
    public long id;
    public long imovelId;
    public boolean visita;
    public String assunto;
    public String mensagem;
    public String telefone;
    public String status;
    public String data;
    public String periodo;

    public static AtendimentoCorretor contato(JSONObject json) {
        AtendimentoCorretor item = new AtendimentoCorretor();
        item.id = json.optLong("id");
        item.imovelId = json.optLong("imovelId");
        item.assunto = json.optString("assunto", "");
        item.mensagem = json.optString("mensagem", "");
        item.telefone = json.optString("telefone", "");
        item.status = json.optString("status", "NOVO");
        return item;
    }

    public static AtendimentoCorretor visita(JSONObject json, JSONObject contato) {
        AtendimentoCorretor item = contato(contato != null ? contato : new JSONObject());
        item.id = json.optLong("id");
        item.imovelId = json.optLong("imovelId");
        item.visita = true;
        item.data = json.optString("dataPreferida", "");
        item.periodo = json.optString("periodo", "");
        item.status = json.optString("status", "PENDENTE");
        return item;
    }
}
