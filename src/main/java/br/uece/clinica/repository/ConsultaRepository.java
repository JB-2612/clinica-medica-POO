package br.uece.clinica.repository;

import br.uece.clinica.model.Consulta;
import br.uece.clinica.model.DetalhesClinicos;
import br.uece.clinica.model.Especialidade;
import br.uece.clinica.model.EstadoConsulta;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class ConsultaRepository {
    private static final String SELECT = "SELECT id, medico_id, paciente_id, data, estado, sintomas, diagnostico, "
            + "tratamento, medicamentos, exames, observacoes, valor_cobrado FROM consultas ";

    private final BancoDados banco;

    public ConsultaRepository(BancoDados banco) {
        this.banco = banco;
    }

    
    public long inserir(long medicoId, long pacienteId, LocalDate data) {
        return banco.inserir("INSERT INTO consultas (medico_id, paciente_id, data, estado, sintomas, diagnostico, "
                + "tratamento, medicamentos, exames, observacoes, valor_cobrado) "
                + "VALUES (?, ?, ?, 'AGENDADA', '', '', '', '', '', '', 0)", medicoId, pacienteId, data);
    }

    
    public void atualizar(Consulta c) {
        DetalhesClinicos d = c.getDetalhes();
        banco.executar("UPDATE consultas SET estado = ?, sintomas = ?, diagnostico = ?, tratamento = ?, "
                + "medicamentos = ?, exames = ?, observacoes = ?, valor_cobrado = ? WHERE id = ?",
                c.getEstado().name(), d.getSintomas(), d.getDiagnostico(), d.getTratamento(),
                d.getMedicamentos(), d.getExames(), d.getObservacoes(), c.getValorCobrado(), c.getId());
    }

    public Consulta buscar(long id) {
        List<Consulta> lista = listar(SELECT + "WHERE id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    
    public List<Consulta> listarDoMedico(long medicoId) {
        return listar(SELECT + "WHERE medico_id = ? ORDER BY data DESC, id DESC", medicoId);
    }

    public List<Consulta> listarDoPaciente(long pacienteId) {
        return listar(SELECT + "WHERE paciente_id = ? ORDER BY data DESC, id DESC", pacienteId);
    }

    public List<Consulta> listarRealizadasDoPaciente(long pacienteId) {
        return listar(SELECT + "WHERE paciente_id = ? AND estado = 'REALIZADA' ORDER BY data DESC, id", pacienteId);
    }

    
    public int contarOcupadas(long medicoId, LocalDate data) {
        return (int) banco.numero("SELECT COUNT(*) FROM consultas WHERE medico_id = ? AND data = ? "
                + "AND estado <> 'CANCELADA'", medicoId, data);
    }

    public boolean existeAtiva(long medicoId, long pacienteId, LocalDate data) {
        return banco.numero("SELECT COUNT(*) FROM consultas WHERE medico_id = ? AND paciente_id = ? "
                + "AND data = ? AND estado <> 'CANCELADA'", medicoId, pacienteId, data) > 0;
    }

    
    public boolean medicoAutorizado(long medicoId, long pacienteId) {
        return banco.numero("SELECT COUNT(*) FROM consultas WHERE medico_id = ? AND paciente_id = ? "
                + "AND estado <> 'CANCELADA'", medicoId, pacienteId) > 0;
    }

    

    public long contarRealizadas() {
        return banco.numero("SELECT COUNT(*) FROM consultas WHERE estado = 'REALIZADA'");
    }

    public long contarRealizadasDoMedico(long medicoId) {
        return banco.numero("SELECT COUNT(*) FROM consultas WHERE medico_id = ? AND estado = 'REALIZADA'", medicoId);
    }

    
    public long[] contarPorEspecialidade() {
        long[] totais = new long[Especialidade.values().length];
        try (PreparedStatement comando = banco.preparar("SELECT m.especialidade, COUNT(*) AS total "
                + "FROM consultas c JOIN medicos m ON m.id = c.medico_id "
                + "WHERE c.estado <> 'CANCELADA' GROUP BY m.especialidade");
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) {
                totais[Especialidade.valueOf(rs.getString("especialidade")).ordinal()] = rs.getLong("total");
            }
        } catch (SQLException erro) {
            throw BancoDados.erro("contar consultas por especialidade", erro);
        }
        return totais;
    }

    

    private List<Consulta> listar(String sql, Object... parametros) {
        List<Consulta> resultado = new ArrayList<>();
        try (PreparedStatement comando = banco.preparar(sql, parametros);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) {
                DetalhesClinicos detalhes = new DetalhesClinicos(rs.getString("sintomas"),
                        rs.getString("diagnostico"), rs.getString("tratamento"), rs.getString("medicamentos"),
                        rs.getString("exames"), rs.getString("observacoes"));
                resultado.add(new Consulta(rs.getLong("id"), rs.getLong("medico_id"), rs.getLong("paciente_id"),
                        rs.getObject("data", LocalDate.class), EstadoConsulta.valueOf(rs.getString("estado")),
                        detalhes, rs.getBigDecimal("valor_cobrado")));
            }
        } catch (SQLException erro) {
            throw BancoDados.erro("consultar consultas", erro);
        }
        return resultado;
    }
}
