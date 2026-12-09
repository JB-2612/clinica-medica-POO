package br.uece.clinica.policy;

import br.uece.clinica.model.Especialidade;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class EspecialidadePolicyTest {
    @Test void limiteDiarioDependeDaEspecialidade() {
        assertEquals(2, RegraFactory.paraEspecialidade(Especialidade.PEDIATRIA).limiteDiario());
        assertEquals(3, RegraFactory.paraEspecialidade(Especialidade.CLINICA_GERAL).limiteDiario());
        assertEquals(3, RegraFactory.paraEspecialidade(Especialidade.CARDIOLOGIA).limiteDiario());
        assertEquals(3, RegraFactory.paraEspecialidade(Especialidade.DERMATOLOGIA).limiteDiario());
    }

    @Test void cardiologiaCobra25PorCentoAMaisNoParticular() {
        EspecialidadePolicy cardiologia = RegraFactory.paraEspecialidade(Especialidade.CARDIOLOGIA);
        assertEquals(new BigDecimal("250.00"), cardiologia.precoParticular(new BigDecimal("200.00")));
        assertEquals(new BigDecimal("275.00"), cardiologia.precoParticular(new BigDecimal("220.00")));
    }

    @Test void demaisEspecialidadesCobramOValorBase() {
        BigDecimal base = new BigDecimal("180.00");
        assertEquals(base, RegraFactory.paraEspecialidade(Especialidade.PEDIATRIA).precoParticular(base));
        assertEquals(base, RegraFactory.paraEspecialidade(Especialidade.CLINICA_GERAL).precoParticular(base));
        assertEquals(base, RegraFactory.paraEspecialidade(Especialidade.DERMATOLOGIA).precoParticular(base));
    }

    @Test void dermatologiaAceitaApenasUnimedEBradesco() {
        EspecialidadePolicy dermatologia = RegraFactory.paraEspecialidade(Especialidade.DERMATOLOGIA);
        assertTrue(dermatologia.aceitaPlano("Unimed"));
        assertTrue(dermatologia.aceitaPlano("bradesco"));
        assertFalse(dermatologia.aceitaPlano("Hapvida"));
        assertFalse(dermatologia.aceitaPlano("SulAmérica"));
    }

    @Test void outrasEspecialidadesAceitamQualquerPlano() {
        assertTrue(RegraFactory.paraEspecialidade(Especialidade.PEDIATRIA).aceitaPlano("Hapvida"));
        assertTrue(RegraFactory.paraEspecialidade(Especialidade.CARDIOLOGIA).aceitaPlano("SulAmérica"));
        assertTrue(RegraFactory.paraEspecialidade(Especialidade.CLINICA_GERAL).aceitaPlano("Unimed"));
    }

    @Test void cadaEspecialidadeRecebeSuaPropriaClasse() {
        assertInstanceOf(PediatriaPolicy.class, RegraFactory.paraEspecialidade(Especialidade.PEDIATRIA));
        assertInstanceOf(CardiologiaPolicy.class, RegraFactory.paraEspecialidade(Especialidade.CARDIOLOGIA));
        assertInstanceOf(DermatologiaPolicy.class, RegraFactory.paraEspecialidade(Especialidade.DERMATOLOGIA));
        assertInstanceOf(ClinicaGeralPolicy.class, RegraFactory.paraEspecialidade(Especialidade.CLINICA_GERAL));
    }
}
