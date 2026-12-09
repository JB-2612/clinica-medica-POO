package br.uece.clinica.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CardiologiaPolicy implements EspecialidadePolicy {
    @Override public int limiteDiario() { return 3; }

    
    @Override
    public BigDecimal precoParticular(BigDecimal valorBase) {
        return valorBase.multiply(new BigDecimal("1.25")).setScale(2, RoundingMode.HALF_UP);
    }

    @Override public boolean aceitaPlano(String plano) { return true; }
}
