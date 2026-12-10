package com.example.vetcard.model;

public class Vacina {
    private long id;
    private long petId;
    private String nomeVacina;
    private String dataAplicacaoIso;
    private String dataReforcoIso;
    private String loteClinica;
    private boolean ativa = true;

    public Vacina() {
    }

    public Vacina(long id, long petId, String nomeVacina, String dataAplicacaoIso, String dataReforcoIso, String loteClinica) {
        this.id = id;
        this.petId = petId;
        this.nomeVacina = nomeVacina;
        this.dataAplicacaoIso = dataAplicacaoIso;
        this.dataReforcoIso = dataReforcoIso;
        this.loteClinica = loteClinica;
        this.ativa = true;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getPetId() {
        return petId;
    }

    public void setPetId(long petId) {
        this.petId = petId;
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