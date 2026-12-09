package br.uece.clinica.repository;

import br.uece.clinica.model.*;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;


public class UsuarioRepository {
    
    private static final String SELECT_USUARIO =
            "SELECT u.id, u.login, u.nome, u.senha_hash, u.tipo, m.especialidade, m.valor_base, p.idade, p.plano "
            + "FROM usuarios u LEFT JOIN medicos m ON m.id = u.id LEFT JOIN pacientes p ON p.id = u.id ";

    private final BancoDados banco;

    public UsuarioRepository(BancoDados banco) {
        this.banco = banco;
    }

    public long contar() {
        return banco.numero("SELECT COUNT(*) FROM usuarios");
    }

    

    public Usuario buscarPorId(long id) {
        List<Usuario> lista = listar(SELECT_USUARIO + "WHERE u.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    
    public Usuario buscarPorLogin(String login) {
        List<Usuario> lista = listar(SELECT_USUARIO + "WHERE u.login = ?", login);
        return lista.isEmpty() ? null : lista.get(0);
    }

    
    public Medico buscarMedico(long id) {
        Usuario usuario = buscarPorId(id);
        return usuario instanceof Medico ? (Medico) usuario : null;
    }

    public Paciente buscarPaciente(long id) {
        Usuario usuario = buscarPorId(id);
        return usuario instanceof Paciente ? (Paciente) usuario : null;
    }

    public List<Medico> listarMedicos() {
        List<Medico> resultado = new ArrayList<>();
        for (Usuario usuario : listar(SELECT_USUARIO + "WHERE u.tipo = 'MEDICO' ORDER BY u.nome")) {
            resultado.add((Medico) usuario);
        }
        return resultado;
    }

    
    public List<Paciente> listarPacientesAutorizados(long medicoId) {
        String sql = SELECT_USUARIO + "WHERE u.tipo = 'PACIENTE' AND EXISTS (SELECT 1 FROM consultas c "
                + "WHERE c.medico_id = ? AND c.paciente_id = u.id AND c.estado <> 'CANCELADA') ORDER BY u.nome";
        List<Paciente> resultado = new ArrayList<>();
        for (Usuario usuario : listar(sql, medicoId)) {
            resultado.add((Paciente) usuario);
        }
        return resultado;
    }

    

    public long inserirPaciente(String login, String nome, String senhaHash, int idade, String plano) {
        long id = inserirUsuario(login, nome, senhaHash, "PACIENTE");
        banco.executar("INSERT INTO pacientes (id, idade, plano) VALUES (?, ?, ?)", id, idade, plano);
        return id;
    }

    public long inserirMedico(String login, String nome, String senhaHash, Especialidade especialidade,
                              Set<String> planos, BigDecimal valorBase) {
        long id = inserirUsuario(login, nome, senhaHash, "MEDICO");
        banco.executar("INSERT INTO medicos (id, especialidade, valor_base) VALUES (?, ?, ?)",
                id, especialidade.name(), valorBase);
        gravarPlanos(id, planos);
        return id;
    }

    public void atualizarPaciente(Paciente paciente) {
        banco.executar("UPDATE usuarios SET nome = ? WHERE id = ?", paciente.getNome(), paciente.getId());
        banco.executar("UPDATE pacientes SET idade = ?, plano = ? WHERE id = ?",
                paciente.getIdade(), paciente.getPlano(), paciente.getId());
    }

    public void atualizarMedico(Medico medico) {
        banco.executar("UPDATE usuarios SET nome = ? WHERE id = ?", medico.getNome(), medico.getId());
        banco.executar("UPDATE medicos SET especialidade = ?, valor_base = ? WHERE id = ?",
                medico.getEspecialidade().name(), medico.getValorBase(), medico.getId());
        banco.executar("DELETE FROM medico_planos WHERE medico_id = ?", medico.getId());
        gravarPlanos(medico.getId(), medico.getPlanos());
    }

    public void atualizarSenha(long id, String senhaHash) {
        banco.executar("UPDATE usuarios SET senha_hash = ? WHERE id = ?", senhaHash, id);
    }

    
    
    public void bloquearMedico(long medicoId) {
        banco.numero("SELECT id FROM medicos WHERE id = ? FOR UPDATE", medicoId);
    }

    

    private long inserirUsuario(String login, String nome, String senhaHash, String tipo) {
        return banco.inserir("INSERT INTO usuarios (login, nome, senha_hash, tipo) VALUES (?, ?, ?, ?)",
                login, nome, senhaHash, tipo);
    }

    private void gravarPlanos(long medicoId, Set<String> planos) {
        for (String plano : planos) {
            banco.executar("INSERT INTO medico_planos (medico_id, plano) VALUES (?, ?)", medicoId, plano);
        }
    }

    private Set<String> buscarPlanos(long medicoId) {
        Set<String> planos = new TreeSet<>();
        try (PreparedStatement comando = banco.preparar("SELECT plano FROM medico_planos WHERE medico_id = ?", medicoId);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) planos.add(rs.getString("plano"));
        } catch (SQLException erro) {
            throw BancoDados.erro("ler os planos do médico", erro);
        }
        return planos;
    }

    private List<Usuario> listar(String sql, Object... parametros) {
        List<Usuario> resultado = new ArrayList<>();
        try (PreparedStatement comando = banco.preparar(sql, parametros);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) resultado.add(lerUsuario(rs));
        } catch (SQLException erro) {
            throw BancoDados.erro("consultar usuários", erro);
        }
        return resultado;
    }

    private Usuario lerUsuario(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        if (rs.getString("tipo").equals("MEDICO")) {
            return new Medico(id, rs.getString("login"), rs.getString("nome"), rs.getString("senha_hash"),
                    Especialidade.valueOf(rs.getString("especialidade")), buscarPlanos(id),
                    rs.getBigDecimal("valor_base"));
        }
        return new Paciente(id, rs.getString("login"), rs.getString("nome"), rs.getString("senha_hash"),
                rs.getInt("idade"), rs.getString("plano"));
    }
}
