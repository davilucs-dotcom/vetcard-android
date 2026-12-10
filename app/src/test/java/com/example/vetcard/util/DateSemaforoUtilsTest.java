package com.example.vetcard.util;

import com.example.vetcard.model.VacinaResumo;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DateSemaforoUtilsTest {

    @Test
    public void conversaoDatasIsoEBr_funcionaCorretamente() {
        assertEquals("09/12/2026", DateSemaforoUtils.isoParaBr("2026-12-09"));
        assertEquals("2026-12-09", DateSemaforoUtils.brParaIso("09/12/2026"));
        assertEquals("", DateSemaforoUtils.isoParaBr(null));
        assertNull(DateSemaforoUtils.brParaIso("31/02/2026"));
    }

    @Test
    public void calculoIntervalosReforco_funcionaCorretamente() {
        assertEquals("2026-04-09", DateSemaforoUtils.adicionarDiasIso("2026-03-10", 30));
        assertEquals("2026-06-08", DateSemaforoUtils.adicionarDiasIso("2026-03-10", 90));
        assertEquals("2026-09-10", DateSemaforoUtils.adicionarMesesIso("2026-03-10", 6));
        assertEquals("2027-03-10", DateSemaforoUtils.adicionarUmAnoIso("2026-03-10"));
        assertEquals("2025-02-28", DateSemaforoUtils.adicionarUmAnoIso("2024-02-29"));
    }

    @Test
    public void validarReforco_rejeitaDataAnteriorAplicacao() {
        assertTrue(DateSemaforoUtils.isReforcoValido("2026-05-10", "2026-05-10"));
        assertTrue(DateSemaforoUtils.isReforcoValido("2026-05-10", "2027-05-10"));
        assertFalse(DateSemaforoUtils.isReforcoValido("2026-05-10", "2026-05-09"));
        assertFalse(DateSemaforoUtils.isReforcoValido(null, "2026-05-10"));
    }

    @Test
    public void classificarSemaforo_respeitaLimitesDeDias() {
        String hoje = DateSemaforoUtils.hojeIso();
        String ontem = DateSemaforoUtils.adicionarDiasIso(hoje, -1);
        String em15Dias = DateSemaforoUtils.adicionarDiasIso(hoje, 15);
        String em16Dias = DateSemaforoUtils.adicionarDiasIso(hoje, 16);

        assertEquals(DateSemaforoUtils.STATUS_ATRASADA, DateSemaforoUtils.classificarSemaforo(ontem));
        assertEquals(DateSemaforoUtils.STATUS_PROXIMO, DateSemaforoUtils.classificarSemaforo(hoje));
        assertEquals(DateSemaforoUtils.STATUS_PROXIMO, DateSemaforoUtils.classificarSemaforo(em15Dias));
        assertEquals(DateSemaforoUtils.STATUS_EM_DIA, DateSemaforoUtils.classificarSemaforo(em16Dias));
    }

    @Test
    public void validarDataIso_aceitaApenasDatasReais() {
        assertTrue(DateSemaforoUtils.isDataIsoValida("2026-12-09"));
        assertTrue(DateSemaforoUtils.isDataIsoValida("2024-02-29"));
        assertFalse(DateSemaforoUtils.isDataIsoValida("2026-02-29"));
        assertFalse(DateSemaforoUtils.isDataIsoValida("2026-13-01"));
        assertFalse(DateSemaforoUtils.isDataIsoValida("09/12/2026"));
        assertFalse(DateSemaforoUtils.isDataIsoValida(""));
        assertFalse(DateSemaforoUtils.isDataIsoValida(null));
    }

    @Test
    public void aptoCrecheHotel_exigeAntirrabicaEPolivalenteEmDia() {
        String hoje = DateSemaforoUtils.hojeIso();
        String futuro = DateSemaforoUtils.adicionarDiasIso(hoje, 60);
        String passado = DateSemaforoUtils.adicionarDiasIso(hoje, -5);

        VacinaResumo antiEmDia = criarDose("Antirrábica", futuro);
        VacinaResumo v10EmDia = criarDose("V10 (Polivalente)", futuro);
        VacinaResumo antiAtrasada = criarDose("Antirrábica", passado);
        VacinaResumo v4EmDia = criarDose("Quádrupla Felina (V4)", futuro);

        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Collections.emptyList()));
        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Collections.singletonList(antiEmDia)));
        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Arrays.asList(antiAtrasada, v10EmDia)));
        assertTrue(DateSemaforoUtils.isAptoCrecheHotel(Arrays.asList(antiEmDia, v10EmDia)));
        assertTrue(DateSemaforoUtils.isAptoCrecheHotel(Arrays.asList(antiAtrasada, antiEmDia, v4EmDia)));
    }

    @Test
    public void aptoCrecheHotel_ignoraDosesInativasDoHistorico() {
        String hoje = DateSemaforoUtils.hojeIso();
        String futuro = DateSemaforoUtils.adicionarDiasIso(hoje, 60);

        VacinaResumo antiHistorica = criarDose("Antirrábica", futuro);
        antiHistorica.setAtiva(false);
        VacinaResumo v10Ativa = criarDose("V10 (Polivalente)", futuro);

        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Arrays.asList(antiHistorica, v10Ativa)));
        assertTrue(DateSemaforoUtils.diagnosticoCrecheHotel(Arrays.asList(antiHistorica, v10Ativa))
                .contains("Antirrábica não registrada"));
    }

    @Test
    public void diagnosticoCrecheHotel_explicaExatamenteOQueFaltaOuVenceu() {
        String hoje = DateSemaforoUtils.hojeIso();
        String futuro = DateSemaforoUtils.adicionarDiasIso(hoje, 90);
        String passado = DateSemaforoUtils.adicionarDiasIso(hoje, -10);

        assertEquals("Cadastre Antirrábica e Polivalente em dia",
                DateSemaforoUtils.diagnosticoCrecheHotel(Collections.emptyList()));

        VacinaResumo antiEmDia = criarDose("Antirrábica", futuro);
        VacinaResumo v10EmDia = criarDose("V10 (Polivalente)", futuro);
        VacinaResumo antiVencida = criarDose("Antirrábica", passado);
        VacinaResumo v8Vencida = criarDose("V8 (Polivalente)", passado);

        assertEquals("Vacinas essenciais em dia",
                DateSemaforoUtils.diagnosticoCrecheHotel(Arrays.asList(antiEmDia, v10EmDia)));
        assertEquals("Pendência: Polivalente (V8/V10 ou V4/V5) não registrada",
                DateSemaforoUtils.diagnosticoCrecheHotel(Collections.singletonList(antiEmDia)));
        assertEquals("Pendência: Antirrábica vencida",
                DateSemaforoUtils.diagnosticoCrecheHotel(Arrays.asList(antiVencida, v10EmDia)));
        assertEquals("Pendências: Antirrábica vencida e Polivalente vencida",
                DateSemaforoUtils.diagnosticoCrecheHotel(Arrays.asList(antiVencida, v8Vencida)));
    }

    @Test
    public void rotuloEPassaporte_tratamDoseHistoricaCorretamente() {
        assertEquals("Renovada (Histórico)", DateSemaforoUtils.rotuloStatus(DateSemaforoUtils.STATUS_HISTORICO));

        String hoje = DateSemaforoUtils.hojeIso();
        String futuro = DateSemaforoUtils.adicionarDiasIso(hoje, 120);
        VacinaResumo doseHistorica = criarDose("Antirrábica", futuro);
        doseHistorica.setNomePet("Thor");
        doseHistorica.setEspecieRaca("Cão - SRD");
        doseHistorica.setDataAplicacaoIso("2025-01-10");
        doseHistorica.setAtiva(false);

        String texto = DateSemaforoUtils.gerarTextoPassaporte(Collections.singletonList(doseHistorica));
        assertTrue(texto.contains("[Renovada (Histórico)]"));
        assertTrue(texto.contains("PENDENTE"));
    }

    private VacinaResumo criarDose(String nomeVacina, String reforcoIso) {
        VacinaResumo dose = new VacinaResumo();
        dose.setNomeVacina(nomeVacina);
        dose.setDataReforcoIso(reforcoIso);
        dose.setAtiva(true);
        return dose;
    }
}