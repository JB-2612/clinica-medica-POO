package br.uece.clinica.model;

public enum Especialidade {
    CLINICA_GERAL("Clínica Geral"),
    PEDIATRIA("Pediatria"),
    CARDIOLOGIA("Cardiologia"),
    DERMATOLOGIA("Dermatologia");

    private final String nome;

    Especialidade(String nome) {
        this.nome = nome;
    }

    public String getNome() { return nome; }

    @Override
    public String toString() { return nome; }
}
