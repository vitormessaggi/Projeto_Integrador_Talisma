package br.com.talisma.imoveis;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import br.com.talisma.imoveis.dados.AtendimentoCorretor;
import br.com.talisma.imoveis.util.Formatos;

public class AtendimentoCorretorAdapter extends RecyclerView.Adapter<AtendimentoCorretorAdapter.Holder> {
    interface Ouvinte {
        void atualizar(AtendimentoCorretor item);
        void abrirImovel(AtendimentoCorretor item);
    }

    private final Ouvinte ouvinte;
    private final List<AtendimentoCorretor> itens = new ArrayList<>();

    AtendimentoCorretorAdapter(Ouvinte ouvinte) { this.ouvinte = ouvinte; }

    void substituir(List<AtendimentoCorretor> novos) {
        itens.clear();
        itens.addAll(novos);
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return itens.size(); }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_atendimento_corretor, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        AtendimentoCorretor item = itens.get(position);
        Context context = holder.itemView.getContext();
        holder.assunto.setText(item.visita ? context.getString(R.string.painel_corretor_visita_numero, item.id)
                : context.getString(R.string.painel_corretor_contato_numero, item.id, item.assunto));
        String status = nomeStatus(context, item.status);
        if (item.visita) status += " · " + Formatos.data(item.data) + " · " + ContatoAdapter.periodo(context, item.periodo);
        holder.status.setText(status);
        holder.mensagem.setText(item.mensagem);
        holder.telefone.setText(context.getString(R.string.painel_corretor_telefone, item.telefone));
        holder.telefone.setVisibility(item.telefone.isEmpty() ? View.GONE : View.VISIBLE);
        holder.atualizar.setVisibility(statusDisponiveis(item).length == 0 ? View.GONE : View.VISIBLE);
        holder.atualizar.setOnClickListener(v -> ouvinte.atualizar(item));
        holder.imovel.setVisibility(item.imovelId > 0 ? View.VISIBLE : View.GONE);
        holder.imovel.setOnClickListener(v -> ouvinte.abrirImovel(item));
    }

    static String[] statusDisponiveis(AtendimentoCorretor item) {
        if (!item.visita) return "ENCERRADO".equals(item.status) ? new String[0]
                : "NOVO".equals(item.status) ? new String[]{"EM_ATENDIMENTO", "ENCERRADO"} : new String[]{"ENCERRADO"};
        if ("PENDENTE".equals(item.status)) return new String[]{"CONFIRMADA", "CANCELADA"};
        if ("CONFIRMADA".equals(item.status)) return new String[]{"CONCLUIDA", "CANCELADA"};
        return new String[0];
    }

    static String nomeStatus(Context context, String status) {
        switch (status) {
            case "NOVO": return context.getString(R.string.painel_corretor_novo);
            case "EM_ATENDIMENTO": return context.getString(R.string.painel_corretor_em_atendimento);
            case "ENCERRADO": return context.getString(R.string.painel_corretor_encerrado);
            case "CONFIRMADA": return context.getString(R.string.contatos_status_confirmada);
            case "CONCLUIDA": return context.getString(R.string.contatos_status_concluida);
            case "CANCELADA": return context.getString(R.string.contatos_status_cancelada);
            default: return context.getString(R.string.contatos_status_pendente);
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView assunto, status, mensagem, telefone;
        final View atualizar, imovel;
        Holder(View view) {
            super(view);
            assunto = view.findViewById(R.id.txtAssuntoAtendimento);
            status = view.findViewById(R.id.txtStatusAtendimento);
            mensagem = view.findViewById(R.id.txtMensagemAtendimento);
            telefone = view.findViewById(R.id.txtTelefoneAtendimento);
            atualizar = view.findViewById(R.id.btnStatusAtendimento);
            imovel = view.findViewById(R.id.btnImovelAtendimento);
        }
    }
}
