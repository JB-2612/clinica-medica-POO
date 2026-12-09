package br.uece.clinica.repository;

import br.uece.clinica.model.Notificacao;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


public class NotificacaoRepository {
    private static final String SELECT = "SELECT id, usuario_id, mensagem, criada_em, lida FROM notificacoes ";

    private final BancoDados banco;

    public NotificacaoRepository(BancoDados banco) {
        this.banco = banco;
    }

    public long inserir(long usuarioId, String mensagem, LocalDateTime criadaEm) {
        return banco.inserir("INSERT INTO notificacoes (usuario_id, mensagem, criada_em, lida) VALUES (?, ?, ?, FALSE)",
                usuarioId, mensagem, criadaEm);
    }

    public void atualizar(Notificacao notificacao) {
        banco.executar("UPDATE notificacoes SET lida = ? WHERE id = ?", notificacao.isLida(), notificacao.getId());
    }

    public Notificacao buscar(long id) {
        List<Notificacao> lista = listar(SELECT + "WHERE id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    
    public List<Notificacao> listarDoUsuario(long usuarioId) {
        return listar(SELECT + "WHERE usuario_id = ? ORDER BY criada_em DESC, id DESC", usuarioId);
    }

    private List<Notificacao> listar(String sql, Object... parametros) {
        List<Notificacao> resultado = new ArrayList<>();
        try (PreparedStatement comando = banco.preparar(sql, parametros);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) {
                resultado.add(new Notificacao(rs.getLong("id"), rs.getLong("usuario_id"), rs.getString("mensagem"),
                        rs.getObject("criada_em", LocalDateTime.class), rs.getBoolean("lida")));
            }
        } catch (SQLException erro) {
            throw BancoDados.erro("consultar notificações", erro);
        }
        return resultado;
    }
}
