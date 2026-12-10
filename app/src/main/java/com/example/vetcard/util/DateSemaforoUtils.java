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
        assertEquals("2027-01-14", DateSemaforoUtils.adicionarDiasIso("2026-12-15", 30));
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
    public void aptoCrecheHotel_exigeAntirrabicaEPolivalenteEmDia() {
        String hoje = DateSemaforoUtils.hojeIso();
        String futuro = DateSemaforoUtils.adicionarDiasIso(hoje, 60);
        String passado = DateSemaforoUtils.adicionarDiasIso(hoje, -5);

        VacinaResumo antiEmDia = criarDose("Antirrábica", futuro);
        VacinaResumo v10EmDia = criarDose("V10 (Polivalente)", futuro);
        VacinaResumo antiAtrasada = criarDose("Antirrábica", passado);
        VacinaResumo v4EmDia = criarDose("Quádrupla Felina (V4)", futuro);
        VacinaResumo vermifugoEmDia = criarDose("Vermífugo", futuro);

        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Collections.emptyList()));
        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Collections.singletonList(antiEmDia)));
        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Collections.singletonList(vermifugoEmDia)));
        assertFalse(DateSemaforoUtils.isAptoCrecheHotel(Arrays.asList(antiAtrasada, v10EmDia)));
        assertTrue(DateSemaforoUtils.isAptoCrecheHotel(Arrays.asList(antiEmDia, v10EmDia)));
        assertTrue(DateSemaforoUtils.isAptoCrecheHotel(Arrays.asList(antiAtrasada, antiEmDia, v4EmDia)));
    }

    @Test
    public void gerarTextoPassaporte_incluiDadosDoPetEStatusCreche() {
        String futuro = DateSemaforoUtils.adicionarDiasIso(DateSemaforoUtils.hojeIso(), 60);
        VacinaResumo d1 = criarDose("Antirrábica", futuro);
        d1.setNomePet("Thor");
        d1.setEspecieRaca("Cão - SRD");
        d1.setDataAplicacaoIso(DateSemaforoUtils.hojeIso());

        VacinaResumo d2 = criarDose("V10 (Polivalente)", futuro);
        d2.setNomePet("Thor");
        d2.setEspecieRaca("Cão - SRD");
        d2.setDataAplicacaoIso(DateSemaforoUtils.hojeIso());

        String texto = DateSemaforoUtils.gerarTextoPassaporte(Arrays.asList(d1, d2));
        assertTrue(texto.contains("Thor"));
        assertTrue(texto.contains("APTO"));
        assertTrue(texto.contains("Antirrábica"));
        assertTrue(texto.contains("V10 (Polivalente)"));
    }

    private VacinaResumo criarDose(String nomeVacina, String reforcoIso) {
        VacinaResumo dose = new VacinaResumo();
        dose.setNomeVacina(nomeVacina);
        dose.setDataReforcoIso(reforcoIso);
        return dose;
    }
}