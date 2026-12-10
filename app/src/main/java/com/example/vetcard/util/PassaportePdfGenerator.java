package com.example.vetcard.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import com.example.vetcard.model.VacinaResumo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public final class PassaportePdfGenerator {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN_X = 40;
    private static final int CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2);
    private static final int MAX_Y = 780;

    private PassaportePdfGenerator() {
    }

    public static File gerarPdfPassaporte(Context context, List<VacinaResumo> dosesPet) throws IOException {
        if (context == null || dosesPet == null || dosesPet.isEmpty()) {
            throw new IOException("Nenhuma dose encontrada para gerar o passaporte.");
        }

        PdfDocument document = new PdfDocument();
        try {
            TextPaint tituloPaint = criarTextPaint("#1F6F6B", 20f, true);
            TextPaint subtituloPaint = criarTextPaint("#475569", 11.5f, false);
            TextPaint secaoPaint = criarTextPaint("#0F172A", 13.5f, true);
            TextPaint textoPaint = criarTextPaint("#1E293B", 11.5f, false);

            boolean apto = DateSemaforoUtils.isAptoCrecheHotel(dosesPet);
            TextPaint seloPaint = criarTextPaint(apto ? "#15803D" : "#B45309", 12f, true);

            Paint linhaPaint = new Paint();
            linhaPaint.setColor(Color.parseColor("#CBD5E1"));
            linhaPaint.setStrokeWidth(1f);

            VacinaResumo primeiro = dosesPet.get(0);
            String nomePet = primeiro.getNomePet() != null ? primeiro.getNomePet() : "Pet";
            String especieRaca = primeiro.getEspecieRaca() != null ? primeiro.getEspecieRaca() : "";
            String chip = primeiro.getCodigoChip() != null ? primeiro.getCodigoChip().trim() : "";

            int pageNumber = 1;
            PdfDocument.Page page = document.startPage(
                    new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create());
            Canvas canvas = page.getCanvas();
            int y = 55;

            y += desenharTextoComQuebra(canvas, "VetCard - Passaporte Sanitário Pet", tituloPaint, MARGIN_X, y, CONTENT_WIDTH);
            y += 4;
            y += desenharTextoComQuebra(canvas, "Emitido offline em " + DateSemaforoUtils.hojeBr(), subtituloPaint, MARGIN_X, y, CONTENT_WIDTH);
            y += 8;
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linhaPaint);
            y += 18;

            y += desenharTextoComQuebra(canvas, "Pet: " + nomePet, secaoPaint, MARGIN_X, y, CONTENT_WIDTH);
            y += 2;
            if (!especieRaca.isEmpty()) {
                y += desenharTextoComQuebra(canvas, "Espécie / Raça: " + especieRaca, textoPaint, MARGIN_X, y, CONTENT_WIDTH);
                y += 2;
            }
            if (!chip.isEmpty()) {
                y += desenharTextoComQuebra(canvas, "Chip / Código: " + chip, textoPaint, MARGIN_X, y, CONTENT_WIDTH);
                y += 2;
            }
            y += desenharTextoComQuebra(
                    canvas,
                    apto ? "Creche / Hotel: APTO (essenciais em dia)" : "Creche / Hotel: PENDENTE (verificar protocolo)",
                    seloPaint,
                    MARGIN_X,
                    y,
                    CONTENT_WIDTH
            );
            y += 10;

            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linhaPaint);
            y += 18;

            y += desenharTextoComQuebra(canvas, "Vacinas e Procedimentos Registrados", secaoPaint, MARGIN_X, y, CONTENT_WIDTH);
            y += 10;

            for (VacinaResumo dose : dosesPet) {
                String vacina = dose.getNomeVacina() != null ? dose.getNomeVacina() : "-";
                String aplicacao = DateSemaforoUtils.isoParaBr(dose.getDataAplicacaoIso());
                String reforco = DateSemaforoUtils.isoParaBr(dose.getDataReforcoIso());
                int status = DateSemaforoUtils.classificarSemaforo(dose.getDataReforcoIso());
                String rotulo = DateSemaforoUtils.rotuloStatus(status);
                String lote = dose.getLoteClinica() != null ? dose.getLoteClinica().trim() : "";

                String linhaTitulo = "• " + vacina + " [" + rotulo + "]";
                String linhaDatas = "Aplicada: " + aplicacao + "   |   Reforço: " + reforco;
                String linhaLote = lote.isEmpty() ? "" : "Lote / Clínica: " + lote;

                StaticLayout layoutTitulo = criarLayout(linhaTitulo, secaoPaint, CONTENT_WIDTH);
                StaticLayout layoutDatas = criarLayout(linhaDatas, textoPaint, CONTENT_WIDTH - 12);
                StaticLayout layoutLote = linhaLote.isEmpty()
                        ? null
                        : criarLayout(linhaLote, subtituloPaint, CONTENT_WIDTH - 12);

                int alturaBloco = layoutTitulo.getHeight() + 2 + layoutDatas.getHeight()
                        + (layoutLote != null ? 2 + layoutLote.getHeight() : 0) + 12;

                if (y + alturaBloco > MAX_Y) {
                    desenharRodape(canvas, subtituloPaint, pageNumber);
                    document.finishPage(page);

                    pageNumber++;
                    page = document.startPage(
                            new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create());
                    canvas = page.getCanvas();
                    y = 50;
                    y += desenharTextoComQuebra(
                            canvas,
                            "VetCard - Passaporte Sanitário (cont.) — Pet: " + nomePet,
                            subtituloPaint,
                            MARGIN_X,
                            y,
                            CONTENT_WIDTH
                    );
                    y += 6;
                    canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linhaPaint);
                    y += 16;
                }

                desenharLayout(canvas, layoutTitulo, MARGIN_X, y);
                y += layoutTitulo.getHeight() + 2;

                desenharLayout(canvas, layoutDatas, MARGIN_X + 12, y);
                y += layoutDatas.getHeight() + 2;

                if (layoutLote != null) {
                    desenharLayout(canvas, layoutLote, MARGIN_X + 12, y);
                    y += layoutLote.getHeight() + 2;
                }
                y += 10;
            }

            desenharRodape(canvas, subtituloPaint, pageNumber);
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

    private static TextPaint criarTextPaint(String hexColor, float textSize, boolean bold) {
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor(hexColor));
        paint.setTextSize(textSize);
        if (bold) {
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        }
        return paint;
    }

    private static StaticLayout criarLayout(String texto, TextPaint paint, int width) {
        return StaticLayout.Builder.obtain(texto, 0, texto.length(), paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .build();
    }

    private static int desenharTextoComQuebra(Canvas canvas, String texto, TextPaint paint, int x, int y, int width) {
        StaticLayout layout = criarLayout(texto, paint, width);
        desenharLayout(canvas, layout, x, y);
        return layout.getHeight();
    }

    private static void desenharLayout(Canvas canvas, StaticLayout layout, int x, int y) {
        canvas.save();
        canvas.translate(x, y);
        layout.draw(canvas);
        canvas.restore();
    }

    private static void desenharRodape(Canvas canvas, TextPaint paint, int pageNumber) {
        canvas.drawText("Página " + pageNumber, PAGE_WIDTH - MARGIN_X - 55, 815, paint);
    }
}