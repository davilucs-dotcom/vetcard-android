package com.example.vetcard.util;

import com.example.vetcard.model.VacinaResumo;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class DateSemaforoUtils {

    public static final int STATUS_TODOS = -1;
    public static final int STATUS_EM_DIA = 0;
    public static final int STATUS_PROXIMO = 1;
    public static final int STATUS_ATRASADA = 2;
    public static final int STATUS_HISTORICO = 3;

    public static final int DIAS_ALERTA_PROXIMO = 15;

    private static final Locale LOCALE_BR = new Locale("pt", "BR");
    private static final String FORMATO_ISO = "yyyy-MM-dd";
    private static final String FORMATO_BR = "dd/MM/yyyy";

    private DateSemaforoUtils() {
    }

    public static String hojeIso() {
        SimpleDateFormat sdf = new SimpleDateFormat(FORMATO_ISO, Locale.US);
        return sdf.format(new Date());
    }

    public static String hojeBr() {
        SimpleDateFormat sdf = new SimpleDateFormat(FORMATO_BR, LOCALE_BR);
        return sdf.format(new Date());
    }

    public static String isoParaBr(String dataIso) {
        if (dataIso == null || dataIso.trim().isEmpty()) {
            return "";
        }
        try {
            SimpleDateFormat sdfIso = new SimpleDateFormat(FORMATO_ISO, Locale.US);
            sdfIso.setLenient(false);
            Date date = sdfIso.parse(dataIso.trim());
            if (date == null) {
                return dataIso;
            }
            return new SimpleDateFormat(FORMATO_BR, LOCALE_BR).format(date);
        } catch (ParseException e) {
            return dataIso;
        }
    }

    public static String brParaIso(String dataBr) {
        if (dataBr == null || dataBr.trim().isEmpty()) {
            return null;
        }
        try {
            SimpleDateFormat sdfBr = new SimpleDateFormat(FORMATO_BR, LOCALE_BR);
            sdfBr.setLenient(false);
            Date date = sdfBr.parse(dataBr.trim());
            if (date == null) {
                return null;
            }
            return new SimpleDateFormat(FORMATO_ISO, Locale.US).format(date);
        } catch (ParseException e) {
            return null;
        }
    }

    public static String formatarIso(int year, int monthZeroBased, int dayOfMonth) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth);
    }

    public static String adicionarUmAnoIso(String dataIso) {
        return adicionarPeriodoIso(dataIso, Calendar.YEAR, 1);
    }

    public static String adicionarDiasIso(String dataIso, int dias) {
        return adicionarPeriodoIso(dataIso, Calendar.DAY_OF_MONTH, dias);
    }

    public static String adicionarMesesIso(String dataIso, int meses) {
        return adicionarPeriodoIso(dataIso, Calendar.MONTH, meses);
    }

    public static int indiceIntervaloSugerido(String dataAplicacaoIso, String dataReforcoIso, String nomeVacina) {
        if (dataAplicacaoIso != null && dataReforcoIso != null) {
            if (dataReforcoIso.equals(adicionarDiasIso(dataAplicacaoIso, 30))) {
                return 0;
            }
            if (dataReforcoIso.equals(adicionarDiasIso(dataAplicacaoIso, 90))) {
                return 1;
            }
            if (dataReforcoIso.equals(adicionarMesesIso(dataAplicacaoIso, 6))) {
                return 2;
            }
            if (dataReforcoIso.equals(adicionarUmAnoIso(dataAplicacaoIso))) {
                return 3;
            }
        }
        String lower = nomeVacina != null ? nomeVacina.toLowerCase(LOCALE_BR) : "";
        if (lower.contains("antipulga") || lower.contains("carrapaticida")) {
            return 0;
        }
        if (lower.contains("vermífugo") || lower.contains("vermifugo")) {
            return 1;
        }
        return 3;
    }

    private static String adicionarPeriodoIso(String dataIso, int campoCalendar, int quantidade) {
        Calendar cal = parseIsoCalendar(dataIso);
        if (cal == null) {
            return dataIso;
        }
        cal.add(campoCalendar, quantidade);
        return new SimpleDateFormat(FORMATO_ISO, Locale.US).format(cal.getTime());
    }

    public static boolean isDataIsoValida(String dataIso) {
        return parseIsoCalendar(dataIso) != null;
    }

    public static boolean isReforcoValido(String dataAplicacaoIso, String dataReforcoIso) {
        if (dataAplicacaoIso == null || dataReforcoIso == null) {
            return false;
        }
        return dataReforcoIso.compareTo(dataAplicacaoIso) >= 0;
    }

    public static long calcularDiasRestantes(String dataReforcoIso) {
        Calendar alvo = parseIsoCalendar(dataReforcoIso);
        if (alvo == null) {
            return 0;
        }
        Calendar hoje = Calendar.getInstance();
        zerarHorario(hoje);
        zerarHorario(alvo);

        long diffMillis = alvo.getTimeInMillis() - hoje.getTimeInMillis();
        return Math.round(diffMillis / 86_400_000.0d);
    }

    public static int classificarSemaforo(String dataReforcoIso) {
        long dias = calcularDiasRestantes(dataReforcoIso);
        if (dias < 0) {
            return STATUS_ATRASADA;
        }
        if (dias <= DIAS_ALERTA_PROXIMO) {
            return STATUS_PROXIMO;
        }
        return STATUS_EM_DIA;
    }

    public static String rotuloStatus(int status) {
        if (status == STATUS_HISTORICO) {
            return "Renovada (Histórico)";
        }
        if (status == STATUS_ATRASADA) {
            return "Atrasada";
        }
        if (status == STATUS_PROXIMO) {
            return "Reforço próximo";
        }
        return "Em dia";
    }

    public static boolean isAptoCrecheHotel(List<VacinaResumo> dosesPet) {
        return avaliarCrecheHotel(dosesPet).apto;
    }

    public static String diagnosticoCrecheHotel(List<VacinaResumo> dosesPet) {
        CrecheStatus status = avaliarCrecheHotel(dosesPet);
        if (status.apto) {
            return "Vacinas essenciais em dia";
        }
        if (dosesPet == null || dosesPet.isEmpty()) {
            return "Cadastre Antirrábica e Polivalente em dia";
        }

        String faltaAnti = null;
        if (!status.temAntirrabicaEmDia) {
            faltaAnti = status.temAntirrabicaCadastrada ? "Antirrábica vencida" : "Antirrábica não registrada";
        }
        String faltaPoli = null;
        if (!status.temPolivalenteEmDia) {
            faltaPoli = status.temPolivalenteCadastrada ? "Polivalente vencida" : "Polivalente (V8/V10 ou V4/V5) não registrada";
        }

        if (faltaAnti != null && faltaPoli != null) {
            return "Pendências: " + faltaAnti + " e " + faltaPoli;
        }
        if (faltaAnti != null) {
            return "Pendência: " + faltaAnti;
        }
        return "Pendência: " + faltaPoli;
    }

    private static CrecheStatus avaliarCrecheHotel(List<VacinaResumo> dosesPet) {
        CrecheStatus status = new CrecheStatus();
        if (dosesPet == null || dosesPet.isEmpty()) {
            return status;
        }

        for (VacinaResumo dose : dosesPet) {
            if (!dose.isAtiva()) {
                continue;
            }
            String nome = dose.getNomeVacina() != null ? dose.getNomeVacina().toLowerCase(LOCALE_BR) : "";
            boolean emDia = classificarSemaforo(dose.getDataReforcoIso()) != STATUS_ATRASADA;

            if (isAntirrabica(nome)) {
                status.temAntirrabicaCadastrada = true;
                if (emDia) {
                    status.temAntirrabicaEmDia = true;
                }
            }
            if (isPolivalente(nome)) {
                status.temPolivalenteCadastrada = true;
                if (emDia) {
                    status.temPolivalenteEmDia = true;
                }
            }
        }
        status.apto = status.temAntirrabicaEmDia && status.temPolivalenteEmDia;
        return status;
    }

    private static boolean isAntirrabica(String nomeLower) {
        return nomeLower.contains("rábica")
                || nomeLower.contains("rabica")
                || nomeLower.contains("antirrábica");
    }

    private static boolean isPolivalente(String nomeLower) {
        return nomeLower.contains("v8")
                || nomeLower.contains("v10")
                || nomeLower.contains("v11")
                || nomeLower.contains("polivalente")
                || nomeLower.contains("quádrupla")
                || nomeLower.contains("quadrupla")
                || nomeLower.contains("quíntupla")
                || nomeLower.contains("quintupla")
                || nomeLower.contains("v3")
                || nomeLower.contains("v4")
                || nomeLower.contains("v5");
    }

    private static final class CrecheStatus {
        boolean temAntirrabicaCadastrada;
        boolean temAntirrabicaEmDia;
        boolean temPolivalenteCadastrada;
        boolean temPolivalenteEmDia;
        boolean apto;
    }

    public static String gerarTextoPassaporte(List<VacinaResumo> dosesPet) {
        if (dosesPet == null || dosesPet.isEmpty()) {
            return "";
        }
        VacinaResumo primeiro = dosesPet.get(0);
        boolean apto = isAptoCrecheHotel(dosesPet);

        StringBuilder sb = new StringBuilder();
        sb.append("VETCARD - PASSAPORTE SANITÁRIO PET\n");
        sb.append("Pet: ").append(primeiro.getNomePet())
                .append(" (").append(primeiro.getEspecieRaca()).append(")\n");
        if (primeiro.getCodigoChip() != null && !primeiro.getCodigoChip().trim().isEmpty()) {
            sb.append("Chip/Código: ").append(primeiro.getCodigoChip().trim()).append("\n");
        }
        if (primeiro.getPesoKg() != null && primeiro.getPesoKg() > 0) {
            sb.append("Peso: ").append(String.format(LOCALE_BR, "%.1f kg", primeiro.getPesoKg())).append("\n");
        }
        sb.append("Status Creche/Hotel: ")
                .append(apto ? "APTO (" + diagnosticoCrecheHotel(dosesPet) + ")"
                        : "PENDENTE (" + diagnosticoCrecheHotel(dosesPet) + ")")
                .append("\n\nVacinas registradas:\n");

        for (VacinaResumo dose : dosesPet) {
            int status = dose.isAtiva() ? classificarSemaforo(dose.getDataReforcoIso()) : STATUS_HISTORICO;
            sb.append("- ").append(dose.getNomeVacina())
                    .append(" | Aplicada: ").append(isoParaBr(dose.getDataAplicacaoIso()))
                    .append(" | Reforço: ").append(isoParaBr(dose.getDataReforcoIso()))
                    .append(" [").append(rotuloStatus(status)).append("]");
            if (dose.getLoteClinica() != null && !dose.getLoteClinica().trim().isEmpty()) {
                sb.append(" | Lote/Clínica: ").append(dose.getLoteClinica().trim());
            }
            sb.append("\n");
        }
        return sb.toString().trim();
    }

    public static long paraTimestampCalendario(String dataIso) {
        Calendar cal = parseIsoCalendar(dataIso);
        if (cal == null) {
            cal = Calendar.getInstance();
        }
        cal.set(Calendar.HOUR_OF_DAY, 9);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        return cal.getTimeInMillis();
    }

    private static Calendar parseIsoCalendar(String dataIso) {
        if (dataIso == null || dataIso.trim().isEmpty()) {
            return null;
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(FORMATO_ISO, Locale.US);
            sdf.setLenient(false);
            Date date = sdf.parse(dataIso.trim());
            if (date == null) {
                return null;
            }
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            return cal;
        } catch (ParseException e) {
            return null;
        }
    }

    private static void zerarHorario(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }
}