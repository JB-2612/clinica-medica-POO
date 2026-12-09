package br.uece.clinica.repository;

import br.uece.clinica.model.Espera;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class EsperaRepository {
    private static final String SELECT = "SELECT id, medico_id, paciente_id, data FROM esperas ";

    private final BancoDados banco;

    public EsperaRepository(BancoDados banco) {
        this.banco = banco;
    }

    public long inserir(long medicoId, long pacienteId, LocalDate data) {
        return banco.inserir("INSERT INTO esperas (medico_id, paciente_id, data) VALUES (?, ?, ?)",
                medicoId, pacienteId, data);
    }

    public void remover(long id) {
        banco.executar("DELETE FROM esperas WHERE id = ?", id);
    }

    public Espera buscar(long id) {
        List<Espera> lista = listar(SELECT + "WHERE id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Espera> listarDoPaciente(long pacienteId) {
        return listar(SELECT + "WHERE paciente_id = ? ORDER BY data, id", pacienteId);
    }

    
    public Espera primeira(long medicoId, LocalDate data) {
        List<Espera> lista = listar(SELECT + "WHERE medico_id = ? AND data = ? ORDER BY id LIMIT 1", medicoId, data);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public int contar(long medicoId, LocalDate data) {
        return (int) banco.numero("SELECT COUNT(*) FROM esperas WHERE medico_id = ? AND data = ?", medicoId, data);
    }

    public boolean existe(long medicoId, long pacienteId, LocalDate data) {
        return banco.numero("SELECT COUNT(*) FROM esperas WHERE medico_id = ? AND paciente_id = ? AND data = ?",
                medicoId, pacienteId, data) > 0;
    }

    private List<Espera> listar(String sql, Object... parametros) {
        List<Espera> resultado = new ArrayList<>();
        try (PreparedStatement comando = banco.preparar(sql, parametros);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) {
                resultado.add(new Espera(rs.getLong("id"), rs.getLong("medico_id"), rs.getLong("paciente_id"),
                        rs.getObject("data", LocalDate.class)));
            }
        } catch (SQLException erro) {
            throw BancoDados.erro("consultar a lista de espera", erro);
        }
        return resultado;
    }
}
