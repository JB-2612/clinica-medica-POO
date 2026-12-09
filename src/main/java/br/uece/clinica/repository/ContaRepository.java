package br.uece.clinica.repository;

import br.uece.clinica.model.Conta;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;


public class ContaRepository {
    private static final String SELECT = "SELECT id, paciente_id, consulta_id, valor, paga FROM contas ";

    private final BancoDados banco;

    public ContaRepository(BancoDados banco) {
        this.banco = banco;
    }

    public long inserir(long pacienteId, long consultaId, BigDecimal valor) {
        return banco.inserir("INSERT INTO contas (paciente_id, consulta_id, valor, paga) VALUES (?, ?, ?, FALSE)",
                pacienteId, consultaId, valor);
    }

    public void atualizar(Conta conta) {
        banco.executar("UPDATE contas SET paga = ? WHERE id = ?", conta.isPaga(), conta.getId());
    }

    public Conta buscar(long id) {
        List<Conta> lista = listar(SELECT + "WHERE id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Conta> listarDoPaciente(long pacienteId) {
        return listar(SELECT + "WHERE paciente_id = ? ORDER BY id DESC", pacienteId);
    }

    private List<Conta> listar(String sql, Object... parametros) {
        List<Conta> resultado = new ArrayList<>();
        try (PreparedStatement comando = banco.preparar(sql, parametros);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) {
                resultado.add(new Conta(rs.getLong("id"), rs.getLong("paciente_id"), rs.getLong("consulta_id"),
                        rs.getBigDecimal("valor"), rs.getBoolean("paga")));
            }
        } catch (SQLException erro) {
            throw BancoDados.erro("consultar contas", erro);
        }
        return resultado;
    }
}
