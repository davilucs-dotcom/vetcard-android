package com.example.vetcard.model;

public class VacinaResumo {
    private long vacinaId;
    private long petId;
    private String nomePet;
    private String especieRaca;
    private String codigoChip;
    private String fotoPath;
    private Double pesoKg;
    private String nomeVacina;
    private String dataAplicacaoIso;
    private String dataReforcoIso;
    private String loteClinica;
    private boolean ativa = true;

    public long getVacinaId() {
        return vacinaId;
    }

    public void setVacinaId(long vacinaId) {
        this.vacinaId = vacinaId;
    }

    public long getPetId() {
        return petId;
    }

    public void setPetId(long petId) {
        this.petId = petId;
    }

    public String getNomePet() {
        return nomePet;
    }

    public void setNomePet(String nomePet) {
        this.nomePet = nomePet;
    }

    public String getEspecieRaca() {
        return especieRaca;
    }

    public void setEspecieRaca(String especieRaca) {
        this.especieRaca = especieRaca;
    }

    public String getCodigoChip() {
        return codigoChip;
    }

    public void setCodigoChip(String codigoChip) {
        this.codigoChip = codigoChip;
    }

    public String getFotoPath() {
        return fotoPath;
    }

    public void setFotoPath(String fotoPath) {
        this.fotoPath = fotoPath;
    }

    public Double getPesoKg() {
        return pesoKg;
    }

    public void setPesoKg(Double pesoKg) {
        this.pesoKg = pesoKg;
    }

    public String getNomeVacina() {
        return nomeVacina;
    }

    public void setNomeVacina(String nomeVacina) {
        this.nomeVacina = nomeVacina;
    }

    public String getDataAplicacaoIso() {
        return dataAplicacaoIso;
    }

    public void setDataAplicacaoIso(String dataAplicacaoIso) {
        this.dataAplicacaoIso = dataAplicacaoIso;
    }

    public String getDataReforcoIso() {
        return dataReforcoIso;
    }

    public void setDataReforcoIso(String dataReforcoIso) {
        this.dataReforcoIso = dataReforcoIso;
    }

    public String getLoteClinica() {
        return loteClinica;
    }

    public void setLoteClinica(String loteClinica) {
        this.loteClinica = loteClinica;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void setAtiva(boolean ativa) {
        this.ativa = ativa;
    }
}