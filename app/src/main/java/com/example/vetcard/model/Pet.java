package com.example.vetcard.model;

public class Pet {
    private long id;
    private String nome;
    private String especieRaca;
    private String codigoChip;

    public Pet() {
    }

    public Pet(long id, String nome, String especieRaca, String codigoChip) {
        this.id = id;
        this.nome = nome;
        this.especieRaca = especieRaca;
        this.codigoChip = codigoChip;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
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

    @Override
    public String toString() {
        return nome != null ? nome : "";
    }
}
