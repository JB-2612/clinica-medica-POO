package br.uece.clinica.model;

public class Paciente extends Usuario {
    public static final String SEM_PLANO = "Não tenho";

    private int idade;
    private String plano;

    public Paciente(long id, String login, String nome, String senhaHash, int idade, String plano) {
        super(id, login, nome, senhaHash);
        this.idade = idade;
        this.plano = plano;
    }

    @Override public String getTipo() { return "PACIENTE"; }
    public int getIdade() { return idade; }
    public String getPlano() { return plano; }
    public void setIdade(int idade) { this.idade = idade; }
    public void setPlano(String plano) { this.plano = plano; }
    public boolean temPlano() { return !plano.equalsIgnoreCase(SEM_PLANO); }
}
