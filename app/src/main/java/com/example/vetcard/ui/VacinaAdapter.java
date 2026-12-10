package com.example.vetcard.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vetcard.R;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.util.DateSemaforoUtils;
import com.example.vetcard.util.PetFotoUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VacinaAdapter extends RecyclerView.Adapter<VacinaAdapter.ViewHolder> {

    public interface OnVacinaActionListener {
        void onRenovarHoje(VacinaResumo item);
        void onEditar(VacinaResumo item);
        void onPassaporte(VacinaResumo item);
        void onExcluir(VacinaResumo item);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final List<VacinaResumo> itens = new ArrayList<>();
    private final Map<Long, Boolean> aptidaoPorPet = new HashMap<>();
    private final OnVacinaActionListener listener;

    public VacinaAdapter(Context context, OnVacinaActionListener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
        setHasStableIds(true);
    }

    public void atualizarLista(List<VacinaResumo> novosItens, Map<Long, Boolean> novaAptidao) {
        itens.clear();
        if (novosItens != null) {
            itens.addAll(novosItens);
        }
        aptidaoPorPet.clear();
        if (novaAptidao != null) {
            aptidaoPorPet.putAll(novaAptidao);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    @Override
    public long getItemId(int position) {
        return itens.get(position).getVacinaId();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = inflater.inflate(R.layout.item_vacina, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        VacinaResumo item = itens.get(position);
        String especie = item.getEspecieRaca() != null && !item.getEspecieRaca().isEmpty()
                ? " (" + item.getEspecieRaca() + ")"
                : "";
        holder.tvPet.setText(item.getNomePet() + especie);
        holder.tvVacina.setText(item.getNomeVacina());
        PetFotoUtils.carregarFoto(holder.ivFotoPet, item.getFotoPath());

        String aplicacaoBr = DateSemaforoUtils.isoParaBr(item.getDataAplicacaoIso());
        String reforcoBr = DateSemaforoUtils.isoParaBr(item.getDataReforcoIso());
        holder.tvDatas.setText("Aplicada: " + aplicacaoBr + "  •  Reforço: " + reforcoBr);

        String lote = item.getLoteClinica() != null ? item.getLoteClinica().trim() : "";
        String chip = item.getCodigoChip() != null ? item.getCodigoChip().trim() : "";
        StringBuilder detalhes = new StringBuilder();
        if (!lote.isEmpty()) {
            detalhes.append("Lote / Clínica: ").append(lote);
        }
        if (!chip.isEmpty()) {
            if (detalhes.length() > 0) detalhes.append("  •  ");
            detalhes.append("Chip: ").append(chip);
        }
        if (detalhes.length() > 0) {
            holder.tvLote.setVisibility(View.VISIBLE);
            holder.tvLote.setText(detalhes.toString());
        } else {
            holder.tvLote.setVisibility(View.GONE);
        }

        int status = item.isAtiva()
                ? DateSemaforoUtils.classificarSemaforo(item.getDataReforcoIso())
                : DateSemaforoUtils.STATUS_HISTORICO;
        aplicarBadgeStatus(holder, status);

        boolean apto = Boolean.TRUE.equals(aptidaoPorPet.get(item.getPetId()));
        aplicarSeloCreche(holder.tvSeloCreche, apto);

        holder.btnRenovar.setVisibility(item.isAtiva() ? View.VISIBLE : View.GONE);
        holder.btnEditar.setOnClickListener(v -> listener.onEditar(item));
        holder.btnRenovar.setOnClickListener(v -> listener.onRenovarHoje(item));
        holder.btnMais.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(context, v);
            popup.getMenu().add(0, 1, 0, R.string.btn_passaporte);
            popup.getMenu().add(0, 2, 1, R.string.btn_excluir);
            popup.setOnMenuItemClickListener(menuItem -> {
                int id = menuItem.getItemId();
                if (id == 1) {
                    listener.onPassaporte(item);
                    return true;
                } else if (id == 2) {
                    listener.onExcluir(item);
                    return true;
                }
                return false;
            });
            popup.show();
        });
    }

    private void aplicarBadgeStatus(ViewHolder holder, int status) {
        int bgColor;
        int textColor;
        int iconRes;

        if (status == DateSemaforoUtils.STATUS_HISTORICO) {
            bgColor = Color.parseColor("#E2E8F0");
            textColor = Color.parseColor("#475569");
            iconRes = R.drawable.ic_status_ok;
        } else if (status == DateSemaforoUtils.STATUS_ATRASADA) {
            bgColor = Color.parseColor("#FFDAD6");
            textColor = Color.parseColor("#BA1A1A");
            iconRes = R.drawable.ic_status_danger;
        } else if (status == DateSemaforoUtils.STATUS_PROXIMO) {
            bgColor = Color.parseColor("#FEF0D1");
            textColor = Color.parseColor("#8C5200");
            iconRes = R.drawable.ic_status_warn;
        } else {
            bgColor = Color.parseColor("#DCF5E5");
            textColor = Color.parseColor("#12733A");
            iconRes = R.drawable.ic_status_ok;
        }

        GradientDrawable bg = (GradientDrawable) holder.badgeStatus.getBackground().mutate();
        bg.setColor(bgColor);
        holder.tvStatus.setText(DateSemaforoUtils.rotuloStatus(status));
        holder.tvStatus.setTextColor(textColor);
        holder.ivStatusIcon.setImageResource(iconRes);
        holder.ivStatusIcon.setColorFilter(textColor);
    }

    private void aplicarSeloCreche(TextView tv, boolean apto) {
        int bgColor = apto ? Color.parseColor("#DCF5E5") : Color.parseColor("#FEF0D1");
        int textColor = apto ? Color.parseColor("#12733A") : Color.parseColor("#8C5200");
        GradientDrawable bg = (GradientDrawable) tv.getBackground().mutate();
        bg.setColor(bgColor);
        tv.setText(apto ? R.string.selo_creche_apto : R.string.selo_creche_pendente);
        tv.setTextColor(textColor);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ShapeableImageView ivFotoPet;
        final TextView tvPet;
        final TextView tvVacina;
        final LinearLayout badgeStatus;
        final ImageView ivStatusIcon;
        final TextView tvStatus;
        final TextView tvDatas;
        final TextView tvLote;
        final TextView tvSeloCreche;
        final MaterialButton btnEditar;
        final MaterialButton btnRenovar;
        final ImageButton btnMais;

        ViewHolder(View view) {
            super(view);
            ivFotoPet = view.findViewById(R.id.ivItemFotoPet);
            tvPet = view.findViewById(R.id.tvItemPet);
            tvVacina = view.findViewById(R.id.tvItemVacina);
            badgeStatus = view.findViewById(R.id.badgeStatus);
            ivStatusIcon = view.findViewById(R.id.ivItemStatusIcon);
            tvStatus = view.findViewById(R.id.tvItemStatus);
            tvDatas = view.findViewById(R.id.tvItemDatas);
            tvLote = view.findViewById(R.id.tvItemLote);
            tvSeloCreche = view.findViewById(R.id.tvItemSeloCreche);
            btnEditar = view.findViewById(R.id.btnItemEditar);
            btnRenovar = view.findViewById(R.id.btnItemRenovar);
            btnMais = view.findViewById(R.id.btnItemMais);
        }
    }
}