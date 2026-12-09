package br.uece.clinica.model;


public abstract class Usuario {
    private final long id;
    private final String login;
    private String nome;
    private String senhaHash;

    public Usuario(long id, String login, String nome, String senhaHash) {
        this.id = id;
        this.login = login;
        this.nome = nome;
        this.senhaHash = senhaHash;
    }

    public long getId() { return id; }
    public String getLogin() { return login; }
    public String getNome() { return nome; }
    public String getSenhaHash() { return senhaHash; }
    public void setNome(String nome) { this.nome = nome; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }

    public abstract String getTipo();

    @Override
    public String toString() { return nome; }
}
