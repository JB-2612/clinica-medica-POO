package br.uece.clinica.policy;

import java.math.BigDecimal;


public interface EspecialidadePolicy {
    int limiteDiario();

    BigDecimal precoParticular(BigDecimal valorBase);

    boolean aceitaPlano(String plano);
}
