package br.uece.clinica.policy;

import java.math.BigDecimal;

public class PediatriaPolicy implements EspecialidadePolicy {
    @Override public int limiteDiario() { return 2; }
    @Override public BigDecimal precoParticular(BigDecimal valorBase) { return valorBase; }
    @Override public boolean aceitaPlano(String plano) { return true; }
}
