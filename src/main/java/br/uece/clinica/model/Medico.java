package br.uece.clinica.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public class Medico extends Usuario {
    private Especialidade especialidade;
    private Set<String> planos;
    private BigDecimal valorBase;

    public Medico(long id, String login, String nome, String senhaHash, Especialidade especialidade,
                  Set<String> planos, BigDecimal valorBase) {
        super(id, login, nome, senhaHash);
        this.especialidade = especialidade;
        this.planos = new TreeSet<>(planos);
        this.valorBase = valorBase;
    }

    @Override public String getTipo() { return "MÉDICO"; }
    public Especialidade getEspecialidade() { return especialidade; }
    public Set<String> getPlanos() { return Collections.unmodifiableSet(planos); }
    public BigDecimal getValorBase() { return valorBase; }
    public void setEspecialidade(Especialidade especialidade) { this.especialidade = especialidade; }
    public void setPlanos(Set<String> planos) { this.planos = new TreeSet<>(planos); }
    public void setValorBase(BigDecimal valorBase) { this.valorBase = valorBase; }
}
