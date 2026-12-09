package br.uece.clinica.service;


public class ContagemMedico {
    private final String nome;
    private final long quantidade;

    public ContagemMedico(String nome, long quantidade) {
        this.nome = nome;
        this.quantidade = quantidade;
    }

    public String getNome() { return nome; }
    public long getQuantidade() { return quantidade; }
}
