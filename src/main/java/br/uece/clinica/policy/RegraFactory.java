package br.uece.clinica.policy;

import br.uece.clinica.model.Especialidade;


public class RegraFactory {
    public static EspecialidadePolicy paraEspecialidade(Especialidade especialidade) {
        if (especialidade == Especialidade.PEDIATRIA) return new PediatriaPolicy();
        if (especialidade == Especialidade.CARDIOLOGIA) return new CardiologiaPolicy();
        if (especialidade == Especialidade.DERMATOLOGIA) return new DermatologiaPolicy();
        return new ClinicaGeralPolicy();
    }
}
