package com.example.vetcard.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.example.vetcard.model.VacinaResumo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public final class PassaportePdfGenerator {

    private PassaportePdfGenerator() {
    }

    public static File gerarPdfPassaporte(Context context, List<VacinaResumo> dosesPet) throws IOException {
        if (context == null || dosesPet == null || dosesPet.isEmpty()) {
            throw new IOException("Nenhuma dose encontrada para gerar o passaporte.");
        }

        PdfDocument document = new PdfDocument();
        try {
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = document.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            Paint tituloPaint = new Paint();
            tituloPaint.setColor(Color.parseColor("#1F6F6B"));
            tituloPaint.setTextSize(20f);
            tituloPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            Paint subtituloPaint = new Paint();
            subtituloPaint.setColor(Color.parseColor("#475569"));
            subtituloPaint.setTextSize(12f);

            Paint secaoPaint = new Paint();
            secaoPaint.setColor(Color.parseColor("#0F172A"));
            secaoPaint.setTextSize(14f);
            secaoPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            Paint textoPaint = new Paint();
            textoPaint.setColor(Color.parseColor("#1E293B"));
            textoPaint.setTextSize(12f);

            Paint seloPaint = new Paint();
            boolean apto = DateSemaforoUtils.isAptoCrecheHotel(dosesPet);
            seloPaint.setColor(Color.parseColor(apto ? "#15803D" : "#B45309"));
            seloPaint.setTextSize(12f);
            seloPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            Paint linhaPaint = new Paint();
            linhaPaint.setColor(Color.parseColor("#CBD5E1"));
            linhaPaint.setStrokeWidth(1f);

            int x = 40;
            int y = 55;

            canvas.drawText("VetCard - Passaporte Sanitário Pet", x, y, tituloPaint);
            y += 20;
            canvas.drawText("Emitido offline em " + DateSemaforoUtils.hojeBr(), x, y, subtituloPaint);
            y += 16;
            canvas.drawLine(x, y, 555, y, linhaPaint);
            y += 24;

            VacinaResumo primeiro = dosesPet.get(0);
            String nomePet = primeiro.getNomePet() != null ? primeiro.getNomePet() : "Pet";
            String especieRaca = primeiro.getEspecieRaca() != null ? primeiro.getEspecieRaca() : "";
            String chip = primeiro.getCodigoChip() != null ? primeiro.getCodigoChip().trim() : "";

            canvas.drawText("Pet: " + nomePet, x, y, secaoPaint);
            y += 18;
            if (!especieRaca.isEmpty()) {
                canvas.drawText("Espécie / Raça: " + especieRaca, x, y, textoPaint);
                y += 16;
            }
            if (!chip.isEmpty()) {
                canvas.drawText("Chip / Código: " + chip, x, y, textoPaint);
                y += 16;
            }
            canvas.drawText(
                    apto ? "Creche / Hotel: APTO (essenciais em dia)" : "Creche / Hotel: PENDENTE (verificar protocolo)",
                    x, y, seloPaint);
            y += 18;

            canvas.drawLine(x, y, 555, y, linhaPaint);
            y += 24;

            canvas.drawText("Vacinas Registradas", x, y, secaoPaint);
            y += 22;

            for (VacinaResumo dose : dosesPet) {
                if (y > 770) break;

                String vacina = dose.getNomeVacina() != null ? dose.getNomeVacina() : "-";
                String aplicacao = DateSemaforoUtils.isoParaBr(dose.getDataAplicacaoIso());
                String reforco = DateSemaforoUtils.isoParaBr(dose.getDataReforcoIso());
                int status = DateSemaforoUtils.classificarSemaforo(dose.getDataReforcoIso());
                String rotulo = DateSemaforoUtils.rotuloStatus(status);
                String lote = dose.getLoteClinica() != null ? dose.getLoteClinica().trim() : "";

                canvas.drawText("• " + vacina + " [" + rotulo + "]", x, y, secaoPaint);
                y += 16;
                canvas.drawText("   Aplicada: " + aplicacao + "   |   Reforço: " + reforco, x, y, textoPaint);
                y += 16;

                if (!lote.isEmpty()) {
                    canvas.drawText("   Lote / Clínica: " + lote, x, y, subtituloPaint);
                    y += 16;
                }
                y += 8;
            }

            document.finishPage(page);

            File pasta = new File(context.getCacheDir(), "passaportes");
            if (!pasta.exists() && !pasta.mkdirs()) {
                throw new IOException("Não foi possível criar a pasta de passaportes.");
            }

            String nomeLimpo = nomePet.replaceAll("[^a-zA-Z0-9_-]", "_").toLowerCase(Locale.ROOT);
            File pdfFile = new File(pasta, "passaporte_" + nomeLimpo + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
                document.writeTo(fos);
            }
            return pdfFile;
        } finally {
            document.close();
        }
    }
}