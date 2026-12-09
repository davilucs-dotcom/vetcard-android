package com.example.vetcard.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.example.vetcard.R;
import com.example.vetcard.model.VacinaResumo;
import com.example.vetcard.util.DateSemaforoUtils;
import com.example.vetcard.util.PetFotoUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class VacinaAdapter extends BaseAdapter {

    public interface OnVacinaActionListener {
        void onEditar(VacinaResumo item);
        void onPassaporte(VacinaResumo item);
        void onExcluir(VacinaResumo item);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final OnVacinaActionListener listener;
    private final List<VacinaResumo> itens = new ArrayList<>();

    public VacinaAdapter(Context context, OnVacinaActionListener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    public void atualizarLista(List<VacinaResumo> novaLista) {
        itens.clear();
        if (novaLista != null) {
            itens.addAll(novaLista);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return itens.size();
    }

    @Override
    public VacinaResumo getItem(int position) {
        return itens.get(position);
    }

    @Override
    public long getItemId(int position) {
        return itens.get(position).getVacinaId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_vacina, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        VacinaResumo item = getItem(position);
        PetFotoUtils.carregarFoto(holder.ivFotoPet, item.getFotoPath());

        holder.tvPet.setText(item.getNomePet() + " (" + item.getEspecieRaca() + ")");
        holder.tvVacina.setText(item.getNomeVacina());

        String datas = "Aplicada: " + DateSemaforoUtils.isoParaBr(item.getDataAplicacaoIso())
                + "  •  Reforço: " + DateSemaforoUtils.isoParaBr(item.getDataReforcoIso());
        holder.tvDatas.setText(datas);

        if (item.getLoteClinica() != null && !item.getLoteClinica().trim().isEmpty()) {
            holder.tvLote.setVisibility(View.VISIBLE);
            holder.tvLote.setText("Lote / Clínica: " + item.getLoteClinica().trim());
        } else {
            holder.tvLote.setVisibility(View.GONE);
        }

        aplicarSemaforo(holder, item.getDataReforcoIso());

        holder.btnEditar.setOnClickListener(v -> listener.onEditar(item));
        holder.btnPassaporte.setOnClickListener(v -> listener.onPassaporte(item));
        holder.btnExcluir.setOnClickListener(v -> listener.onExcluir(item));

        return convertView;
    }

    private void aplicarSemaforo(ViewHolder holder, String dataReforcoIso) {
        int status = DateSemaforoUtils.classificarSemaforo(dataReforcoIso);
        holder.tvStatus.setText(DateSemaforoUtils.rotuloStatus(status));

        int corTexto;
        int corFundo;
        int iconeRes;

        if (status == DateSemaforoUtils.STATUS_ATRASADA) {
            corTexto = ContextCompat.getColor(context, R.color.status_danger);
            corFundo = ContextCompat.getColor(context, R.color.status_danger_bg);
            iconeRes = R.drawable.ic_status_danger;
        } else if (status == DateSemaforoUtils.STATUS_PROXIMO) {
            corTexto = ContextCompat.getColor(context, R.color.status_warn);
            corFundo = ContextCompat.getColor(context, R.color.status_warn_bg);
            iconeRes = R.drawable.ic_status_warn;
        } else {
            corTexto = ContextCompat.getColor(context, R.color.status_ok);
            corFundo = ContextCompat.getColor(context, R.color.status_ok_bg);
            iconeRes = R.drawable.ic_status_ok;
        }

        holder.tvStatus.setTextColor(corTexto);
        holder.ivStatusIcon.setImageResource(iconeRes);

        Drawable bg = holder.badgeStatus.getBackground();
        if (bg != null) {
            Drawable wrapped = DrawableCompat.wrap(bg.mutate());
            DrawableCompat.setTint(wrapped, corFundo);
            holder.badgeStatus.setBackground(wrapped);
        }
    }

    private static class ViewHolder {
        final ShapeableImageView ivFotoPet;
        final TextView tvPet;
        final TextView tvVacina;
        final LinearLayout badgeStatus;
        final ImageView ivStatusIcon;
        final TextView tvStatus;
        final TextView tvDatas;
        final TextView tvLote;
        final MaterialButton btnEditar;
        final MaterialButton btnPassaporte;
        final MaterialButton btnExcluir;

        ViewHolder(View view) {
            ivFotoPet = view.findViewById(R.id.ivItemFotoPet);
            tvPet = view.findViewById(R.id.tvItemPet);
            tvVacina = view.findViewById(R.id.tvItemVacina);
            badgeStatus = view.findViewById(R.id.badgeStatus);
            ivStatusIcon = view.findViewById(R.id.ivItemStatusIcon);
            tvStatus = view.findViewById(R.id.tvItemStatus);
            tvDatas = view.findViewById(R.id.tvItemDatas);
            tvLote = view.findViewById(R.id.tvItemLote);
            btnEditar = view.findViewById(R.id.btnItemEditar);
            btnPassaporte = view.findViewById(R.id.btnItemPassaporte);
            btnExcluir = view.findViewById(R.id.btnItemExcluir);
        }
    }
}