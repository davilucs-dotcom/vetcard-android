package com.example.vetcard.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import com.example.vetcard.model.VacinaResumo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PassaportePdfGenerator {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN_X = 36;
    private static final int CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2);
    private static final int MAX_Y = 748;
    private static final int FOTO_SIZE_PDF = 74;

    private static final int COL_VACINA_X = MARGIN_X + 6;
    private static final int COL_VACINA_W = 162;
    private static final int COL_APLICACAO_X = MARGIN_X + 174;
    private static final int COL_APLICACAO_W = 64;
    private static final int COL_REFORCO_X = MARGIN_X + 244;
    private static final int COL_REFORCO_W = 64;
    private static final int COL_STATUS_X = MARGIN_X + 314;
    private static final int COL_STATUS_W = 82;
    private static final int COL_LOTE_X = MARGIN_X + 402;
    private static final int COL_LOTE_W = 115;

    private PassaportePdfGenerator() {
    }

    public static File gerarPdfPassaporte(Context context, List<VacinaResumo> dosesPet) throws IOException {
        if (context == null || dosesPet == null || dosesPet.isEmpty()) {
            throw new IOException("Nenhuma dose encontrada para gerar o passaporte.");
        }

        List<VacinaResumo> vacinas = new ArrayList<>();
        List<VacinaResumo> antiparasitarios = new ArrayList<>();
        for (VacinaResumo dose : dosesPet) {
            if (isAntiparasitario(dose.getNomeVacina())) {
                antiparasitarios.add(dose);
            } else {
                vacinas.add(dose);
            }
        }

        PdfDocument document = new PdfDocument();
        Bitmap fotoPet = null;
        try {
            TextPaint headerLabelPaint = criarTextPaint("#B2DFDB", 9f, true);
            TextPaint headerTitlePaint = criarTextPaint("#FFFFFF", 16.5f, true);
            TextPaint headerMetaPaint = criarTextPaint("#E0F2F1", 9.5f, false);
            TextPaint secaoPaint = criarTextPaint("#087B70", 11f, true);
            TextPaint nomePetPaint = criarTextPaint("#0F172A", 14f, true);
            TextPaint labelCampoPaint = criarTextPaint("#64748B", 8.5f, true);
            TextPaint valorCampoPaint = criarTextPaint("#1E293B", 10.5f, false);
            TextPaint tableHeaderPaint = criarTextPaint("#087B70", 9f, true);
            TextPaint cellBoldPaint = criarTextPaint("#0F172A", 9.5f, true);
            TextPaint cellPaint = criarTextPaint("#334155", 9.5f, false);
            TextPaint rodapePaint = criarTextPaint("#64748B", 8.5f, false);

            VacinaResumo primeiro = dosesPet.get(0);
            String nomePet = textoSeguro(primeiro.getNomePet(), "Pet");
            String especieRaca = textoSeguro(primeiro.getEspecieRaca(), "-");
            String chip = textoSeguro(primeiro.getCodigoChip(), "Não informado");
            String peso = (primeiro.getPesoKg() != null && primeiro.getPesoKg() > 0)
                    ? String.format(new Locale("pt", "BR"), "%.1f kg", primeiro.getPesoKg())
                    : "Não informado";
            boolean apto = DateSemaforoUtils.isAptoCrecheHotel(dosesPet);

            fotoPet = carregarBitmapFoto(primeiro.getFotoPath());

            int[] pageNumber = {1};
            PdfDocument.Page[] pageRef = {
                    document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber[0]).create())
            };
            Canvas[] canvasRef = {pageRef[0].getCanvas()};

            // Faixa superior estilo passaporte
            Paint bannerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bannerPaint.setColor(Color.parseColor("#087B70"));
            canvasRef[0].drawRect(0, 0, PAGE_WIDTH, 74, bannerPaint);

            canvasRef[0].drawText("VETCARD  •  CONTROLE SANITÁRIO OFFLINE", MARGIN_X, 26, headerLabelPaint);
            canvasRef[0].drawText("PASSAPORTE SANITÁRIO PET", MARGIN_X, 49, headerTitlePaint);

            String docCodigo = String.format(Locale.US, "DOC #VC-%04d", Math.max(1L, primeiro.getPetId()));
            String dataEmissao = "Emissão: " + DateSemaforoUtils.hojeBr();
            canvasRef[0].drawText(docCodigo, PAGE_WIDTH - MARGIN_X - 78, 28, headerMetaPaint);
            canvasRef[0].drawText(dataEmissao, PAGE_WIDTH - MARGIN_X - 96, 48, headerMetaPaint);

            int y = 92;

            // Cartão de identificação do animal
            int cardTop = y;
            int larguraTextoCard = CONTENT_WIDTH - FOTO_SIZE_PDF - 40;
            int col1X = MARGIN_X + 14;
            int col2X = MARGIN_X + 14 + (larguraTextoCard / 2) + 6;
            int colW = (larguraTextoCard / 2) - 8;

            StaticLayout layoutNome = criarLayout(nomePet, nomePetPaint, larguraTextoCard);
            StaticLayout layoutEspecie = criarLayout(especieRaca, valorCampoPaint, colW);
            StaticLayout layoutPeso = criarLayout(peso, valorCampoPaint, colW);
            StaticLayout layoutChip = criarLayout(chip, valorCampoPaint, colW);

            String textoSelo = apto
                    ? "CRECHE / HOTEL: APTO (" + DateSemaforoUtils.diagnosticoCrecheHotel(dosesPet) + ")"
                    : "CRECHE / HOTEL: PENDENTE — " + DateSemaforoUtils.diagnosticoCrecheHotel(dosesPet);
            TextPaint seloPaint = criarTextPaint(apto ? "#15803D" : "#B45309", 9f, true);
            int maxBadgeWidth = Math.max(160, larguraTextoCard - 12);
            StaticLayout layoutSelo = criarLayout(textoSelo, seloPaint, maxBadgeWidth - 16);
            int badgeHeight = Math.max(18, layoutSelo.getHeight() + 8);

            int alturaLinha1 = Math.max(layoutEspecie.getHeight(), layoutPeso.getHeight());
            int cardHeight = 14 + 12 + 4 + layoutNome.getHeight() + 10
                    + 11 + alturaLinha1 + 8
                    + 11 + layoutChip.getHeight() + 12
                    + badgeHeight + 14;
            cardHeight = Math.max(cardHeight, FOTO_SIZE_PDF + 28);

            Paint cardBg = new Paint(Paint.ANTI_ALIAS_FLAG);
            cardBg.setColor(Color.parseColor("#F7F9F8"));
            RectF cardRect = new RectF(MARGIN_X, cardTop, PAGE_WIDTH - MARGIN_X, cardTop + cardHeight);
            canvasRef[0].drawRoundRect(cardRect, 10, 10, cardBg);

            Paint cardBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            cardBorder.setStyle(Paint.Style.STROKE);
            cardBorder.setStrokeWidth(1f);
            cardBorder.setColor(Color.parseColor("#CBD5E1"));
            canvasRef[0].drawRoundRect(cardRect, 10, 10, cardBorder);

            float fotoX = PAGE_WIDTH - MARGIN_X - 14 - FOTO_SIZE_PDF;
            float fotoY = cardTop + (cardHeight - FOTO_SIZE_PDF) / 2f;
            if (fotoPet != null) {
                desenharFotoCircular(canvasRef[0], fotoPet, fotoX, fotoY, FOTO_SIZE_PDF);
            } else {
                desenharPlaceholderFoto(canvasRef[0], fotoX, fotoY, FOTO_SIZE_PDF, labelCampoPaint);
            }

            int cy = cardTop + 14;
            canvasRef[0].drawText("IDENTIFICAÇÃO DO ANIMAL", col1X, cy + 9, secaoPaint);
            cy += 16;

            desenharLayout(canvasRef[0], layoutNome, col1X, cy);
            cy += layoutNome.getHeight() + 10;

            canvasRef[0].drawText("ESPÉCIE / RAÇA", col1X, cy + 8, labelCampoPaint);
            canvasRef[0].drawText("PESO", col2X, cy + 8, labelCampoPaint);
            cy += 11;

            desenharLayout(canvasRef[0], layoutEspecie, col1X, cy);
            desenharLayout(canvasRef[0], layoutPeso, col2X, cy);
            cy += alturaLinha1 + 8;

            canvasRef[0].drawText("MICROCHIP / CÓDIGO", col1X, cy + 8, labelCampoPaint);
            cy += 11;
            desenharLayout(canvasRef[0], layoutChip, col1X, cy);
            cy += layoutChip.getHeight() + 10;

            desenharBadge(
                    canvasRef[0],
                    layoutSelo,
                    seloPaint,
                    col1X,
                    cy,
                    apto ? "#DCFCE7" : "#FEF3C7",
                    maxBadgeWidth
            );

            y = cardTop + cardHeight + 20;

            int secaoNumero = 1;
            if (!vacinas.isEmpty()) {
                y = desenharSecaoTabela(
                        document, pageRef, canvasRef, pageNumber, y,
                        secaoNumero + ". IMUNIZAÇÃO (VACINAS)", vacinas, nomePet,
                        secaoPaint, tableHeaderPaint, cellBoldPaint, cellPaint, rodapePaint
                );
                secaoNumero++;
            }

            if (!antiparasitarios.isEmpty()) {
                if (!vacinas.isEmpty()) {
                    y += 14;
                }
                y = desenharSecaoTabela(
                        document, pageRef, canvasRef, pageNumber, y,
                        secaoNumero + ". CONTROLE ANTIPARASITÁRIO", antiparasitarios, nomePet,
                        secaoPaint, tableHeaderPaint, cellBoldPaint, cellPaint, rodapePaint
                );
            }

            // Bloco final para carimbo / assinatura veterinária
            int alturaBlocoAssinatura = 60;
            if (y + alturaBlocoAssinatura + 14 > MAX_Y + 28) {
                desenharRodapePagina(canvasRef[0], rodapePaint, pageNumber[0]);
                document.finishPage(pageRef[0]);

                pageNumber[0]++;
                pageRef[0] = document.startPage(
                        new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber[0]).create());
                canvasRef[0] = pageRef[0].getCanvas();
                y = desenharCabecalhoContinuacao(canvasRef[0], nomePet, secaoPaint, rodapePaint);
            }

            y += 14;
            desenharBlocoCarimbo(canvasRef[0], y, labelCampoPaint, rodapePaint);
            desenharRodapePagina(canvasRef[0], rodapePaint, pageNumber[0]);
            document.finishPage(pageRef[0]);

            File pasta = new File(context.getCacheDir(), "passaportes");
            if (!pasta.exists() && !pasta.mkdirs()) {
                throw new IOException("Não foi possível criar a pasta de passaportes.");
            }
            limparPdfsAntigos(pasta);

            String nomeLimpo = nomePet.replaceAll("[^a-zA-Z0-9_-]", "_").toLowerCase(Locale.ROOT);
            if (nomeLimpo.isEmpty()) {
                nomeLimpo = "pet";
            }
            File pdfFile = new File(pasta, "passaporte_" + primeiro.getPetId() + "_" + nomeLimpo + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
                document.writeTo(fos);
            }
            return pdfFile;
        } finally {
            if (fotoPet != null && !fotoPet.isRecycled()) {
                fotoPet.recycle();
            }
            document.close();
        }
    }

    private static int desenharSecaoTabela(
            PdfDocument document,
            PdfDocument.Page[] pageRef,
            Canvas[] canvasRef,
            int[] pageNumber,
            int y,
            String tituloSecao,
            List<VacinaResumo> itens,
            String nomePet,
            TextPaint secaoPaint,
            TextPaint tableHeaderPaint,
            TextPaint cellBoldPaint,
            TextPaint cellPaint,
            TextPaint rodapePaint
    ) {
        if (y + 52 > MAX_Y) {
            desenharRodapePagina(canvasRef[0], rodapePaint, pageNumber[0]);
            document.finishPage(pageRef[0]);

            pageNumber[0]++;
            pageRef[0] = document.startPage(
                    new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber[0]).create());
            canvasRef[0] = pageRef[0].getCanvas();
            y = desenharCabecalhoContinuacao(canvasRef[0], nomePet, secaoPaint, rodapePaint);
        }

        canvasRef[0].drawText(tituloSecao, MARGIN_X, y + 10, secaoPaint);
        y += 18;
        y = desenharCabecalhoTabela(canvasRef[0], y, tableHeaderPaint);

        Paint zebraPaint = new Paint();
        zebraPaint.setColor(Color.parseColor("#F8FAFC"));
        Paint linhaTabelaPaint = new Paint();
        linhaTabelaPaint.setColor(Color.parseColor("#E2E8F0"));
        linhaTabelaPaint.setStrokeWidth(0.8f);

        for (int i = 0; i < itens.size(); i++) {
            VacinaResumo dose = itens.get(i);
            String vacina = textoSeguro(dose.getNomeVacina(), "-");
            String aplicacao = DateSemaforoUtils.isoParaBr(dose.getDataAplicacaoIso());
            String reforco = DateSemaforoUtils.isoParaBr(dose.getDataReforcoIso());
            int status = DateSemaforoUtils.classificarSemaforo(dose.getDataReforcoIso());
            String rotuloStatus = DateSemaforoUtils.rotuloStatus(status);
            String lote = textoSeguro(dose.getLoteClinica(), "-");

            StaticLayout layoutVacina = criarLayout(vacina, cellBoldPaint, COL_VACINA_W);
            StaticLayout layoutAplicacao = criarLayout(aplicacao, cellPaint, COL_APLICACAO_W);
            StaticLayout layoutReforco = criarLayout(reforco, cellPaint, COL_REFORCO_W);
            StaticLayout layoutLote = criarLayout(lote, cellPaint, COL_LOTE_W);

            int alturaTexto = Math.max(
                    Math.max(layoutVacina.getHeight(), layoutLote.getHeight()),
                    Math.max(layoutAplicacao.getHeight(), layoutReforco.getHeight())
            );
            int rowHeight = Math.max(26, alturaTexto + 12);

            if (y + rowHeight > MAX_Y) {
                desenharRodapePagina(canvasRef[0], rodapePaint, pageNumber[0]);
                document.finishPage(pageRef[0]);

                pageNumber[0]++;
                pageRef[0] = document.startPage(
                        new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber[0]).create());
                canvasRef[0] = pageRef[0].getCanvas();
                y = desenharCabecalhoContinuacao(canvasRef[0], nomePet, secaoPaint, rodapePaint);
                canvasRef[0].drawText(tituloSecao + " (cont.)", MARGIN_X, y + 10, secaoPaint);
                y += 18;
                y = desenharCabecalhoTabela(canvasRef[0], y, tableHeaderPaint);
            }

            if (i % 2 == 1) {
                canvasRef[0].drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, zebraPaint);
            }

            int textY = y + 6;
            desenharLayout(canvasRef[0], layoutVacina, COL_VACINA_X, textY);
            desenharLayout(canvasRef[0], layoutAplicacao, COL_APLICACAO_X, textY);
            desenharLayout(canvasRef[0], layoutReforco, COL_REFORCO_X, textY);
            desenharBadgeStatusTabela(canvasRef[0], rotuloStatus, status, COL_STATUS_X, y + (rowHeight - 16) / 2);
            desenharLayout(canvasRef[0], layoutLote, COL_LOTE_X, textY);

            y += rowHeight;
            canvasRef[0].drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linhaTabelaPaint);
        }
        return y;
    }

    private static int desenharCabecalhoContinuacao(
            Canvas canvas,
            String nomePet,
            TextPaint secaoPaint,
            TextPaint rodapePaint
    ) {
        canvas.drawText("VETCARD  •  PASSAPORTE SANITÁRIO PET", MARGIN_X, 36, secaoPaint);
        canvas.drawText("Pet: " + nomePet + " (continuação)", MARGIN_X, 50, rodapePaint);
        Paint linha = new Paint();
        linha.setColor(Color.parseColor("#CBD5E1"));
        linha.setStrokeWidth(1f);
        canvas.drawLine(MARGIN_X, 58, PAGE_WIDTH - MARGIN_X, 58, linha);
        return 72;
    }

    private static int desenharCabecalhoTabela(Canvas canvas, int y, TextPaint headerPaint) {
        Paint bg = new Paint();
        bg.setColor(Color.parseColor("#E8F4F0"));
        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 22, bg);

        int baseY = y + 14;
        canvas.drawText("VACINA / PROCED.", COL_VACINA_X, baseY, headerPaint);
        canvas.drawText("APLICAÇÃO", COL_APLICACAO_X, baseY, headerPaint);
        canvas.drawText("REFORÇO", COL_REFORCO_X, baseY, headerPaint);
        canvas.drawText("STATUS", COL_STATUS_X, baseY, headerPaint);
        canvas.drawText("LOTE / CLÍNICA", COL_LOTE_X, baseY, headerPaint);
        return y + 22;
    }

    private static void desenharBadgeStatusTabela(Canvas canvas, String rotulo, int status, int x, int y) {
        String bgHex = "#DCFCE7";
        String textHex = "#15803D";
        if (status == DateSemaforoUtils.STATUS_PROXIMO) {
            bgHex = "#FEF3C7";
            textHex = "#B45309";
        } else if (status == DateSemaforoUtils.STATUS_ATRASADA) {
            bgHex = "#FEE2E2";
            textHex = "#B91C1C";
        }

        TextPaint tp = criarTextPaint(textHex, 8.5f, true);
        float textW = tp.measureText(rotulo);
        float padX = 6f;
        float w = Math.min(COL_STATUS_W - 4, textW + padX * 2);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor(bgHex));
        RectF pill = new RectF(x, y, x + w, y + 16);
        canvas.drawRoundRect(pill, 8, 8, bg);
        canvas.drawText(rotulo, x + padX, y + 11, tp);
    }

    private static void desenharBadge(
            Canvas canvas,
            StaticLayout layout,
            TextPaint tp,
            int x,
            int y,
            String bgHex,
            int maxWidth
    ) {
        float maxLineW = 0f;
        for (int i = 0; i < layout.getLineCount(); i++) {
            maxLineW = Math.max(maxLineW, layout.getLineWidth(i));
        }
        float pillW = Math.min(maxWidth, maxLineW + 16f);
        float pillH = Math.max(18f, layout.getHeight() + 8f);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor(bgHex));
        RectF pill = new RectF(x, y, x + pillW, y + pillH);
        canvas.drawRoundRect(pill, 9, 9, bg);
        desenharLayout(canvas, layout, x + 8, y + 4);
    }

    private static void desenharBlocoCarimbo(Canvas canvas, int y, TextPaint labelPaint, TextPaint notaPaint) {
        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(0.9f);
        border.setColor(Color.parseColor("#CBD5E1"));

        RectF box = new RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 58);
        canvas.drawRoundRect(box, 8, 8, border);

        canvas.drawText("CONFERÊNCIA / CARIMBO VETERINÁRIO", MARGIN_X + 12, y + 15, labelPaint);
        Paint linhaAssinatura = new Paint();
        linhaAssinatura.setColor(Color.parseColor("#94A3B8"));
        linhaAssinatura.setStrokeWidth(0.8f);
        canvas.drawLine(MARGIN_X + 12, y + 40, MARGIN_X + 230, y + 40, linhaAssinatura);
        canvas.drawText("Assinatura e CRMV (quando impresso)", MARGIN_X + 12, y + 51, notaPaint);

        StaticLayout aviso = criarLayout(
                "Documento digital para controle pessoal e creche/hotel. Não substitui o Passaporte oficial do MAPA/CVI.",
                notaPaint,
                250
        );
        desenharLayout(canvas, aviso, MARGIN_X + 255, y + 18);
    }

    private static boolean isAntiparasitario(String nomeVacina) {
        if (nomeVacina == null) return false;
        String lower = nomeVacina.trim().toLowerCase(new Locale("pt", "BR"));
        return lower.contains("antipulga")
                || lower.contains("carrapaticida")
                || lower.contains("vermífugo")
                || lower.contains("vermifugo");
    }

    private static String textoSeguro(String valor, String fallback) {
        if (valor == null || valor.trim().isEmpty()) {
            return fallback;
        }
        return valor.trim();
    }

    private static Bitmap carregarBitmapFoto(String fotoPath) {
        if (fotoPath == null || fotoPath.trim().isEmpty()) {
            return null;
        }
        File arquivo = new File(fotoPath);
        if (!arquivo.exists()) {
            return null;
        }
        return BitmapFactory.decodeFile(arquivo.getAbsolutePath());
    }

    private static void desenharFotoCircular(Canvas canvas, Bitmap bitmap, float x, float y, int size) {
        RectF destino = new RectF(x, y, x + size, y + size);
        Path clip = new Path();
        clip.addOval(destino, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(clip);
        canvas.drawBitmap(bitmap, null, destino, new Paint(Paint.FILTER_BITMAP_FLAG));
        canvas.restore();

        Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
        borda.setStyle(Paint.Style.STROKE);
        borda.setStrokeWidth(2f);
        borda.setColor(Color.parseColor("#087B70"));
        canvas.drawOval(destino, borda);
    }

    private static void desenharPlaceholderFoto(Canvas canvas, float x, float y, int size, TextPaint labelPaint) {
        RectF area = new RectF(x, y, x + size, y + size);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor("#E2E8F0"));
        canvas.drawOval(area, bg);

        Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
        borda.setStyle(Paint.Style.STROKE);
        borda.setStrokeWidth(1.5f);
        borda.setColor(Color.parseColor("#CBD5E1"));
        canvas.drawOval(area, borda);

        String texto = "SEM FOTO";
        float tw = labelPaint.measureText(texto);
        canvas.drawText(texto, x + (size - tw) / 2f, y + (size / 2f) + 3f, labelPaint);
    }

    private static void limparPdfsAntigos(File pasta) {
        File[] arquivos = pasta.listFiles();
        if (arquivos == null) {
            return;
        }
        for (File arquivo : arquivos) {
            if (arquivo.isFile() && arquivo.getName().endsWith(".pdf")) {
                //noinspection ResultOfMethodCallIgnored
                arquivo.delete();
            }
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

    private static void desenharLayout(Canvas canvas, StaticLayout layout, int x, int y) {
        canvas.save();
        canvas.translate(x, y);
        layout.draw(canvas);
        canvas.restore();
    }

    private static void desenharRodapePagina(Canvas canvas, TextPaint paint, int pageNumber) {
        canvas.drawText("VetCard — Passaporte Sanitário Pet", MARGIN_X, 822, paint);
        canvas.drawText("Página " + pageNumber, PAGE_WIDTH - MARGIN_X - 46, 822, paint);
    }
}