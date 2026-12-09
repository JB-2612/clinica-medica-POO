package br.uece.clinica.repository;

import br.uece.clinica.model.Avaliacao;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


public class AvaliacaoRepository {
    private final BancoDados banco;

    public AvaliacaoRepository(BancoDados banco) {
        this.banco = banco;
    }

    public long inserir(long consultaId, int estrelas, String texto, LocalDateTime criadaEm) {
        return banco.inserir("INSERT INTO avaliacoes (consulta_id, estrelas, texto, criada_em) VALUES (?, ?, ?, ?)",
                consultaId, estrelas, texto, criadaEm);
    }

    public boolean existeDaConsulta(long consultaId) {
        return banco.numero("SELECT COUNT(*) FROM avaliacoes WHERE consulta_id = ?", consultaId) > 0;
    }

    
    public List<Avaliacao> listarDoMedico(long medicoId) {
        List<Avaliacao> resultado = new ArrayList<>();
        try (PreparedStatement comando = banco.preparar("SELECT a.id, a.consulta_id, a.estrelas, a.texto, a.criada_em "
                + "FROM avaliacoes a JOIN consultas c ON c.id = a.consulta_id WHERE c.medico_id = ? "
                + "ORDER BY a.criada_em DESC, a.id DESC", medicoId);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) {
                resultado.add(new Avaliacao(rs.getLong("id"), rs.getLong("consulta_id"), rs.getInt("estrelas"),
                        rs.getString("texto"), rs.getObject("criada_em", LocalDateTime.class)));
            }
        } catch (SQLException erro) {
            throw BancoDados.erro("consultar avaliações", erro);
        }
        return resultado;
    }

    
    public double mediaGeral() {
        try (PreparedStatement comando = banco.preparar("SELECT AVG(estrelas) FROM avaliacoes");
             ResultSet rs = comando.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0; 
        } catch (SQLException erro) {
            throw BancoDados.erro("calcular a média das avaliações", erro);
        }
    }
}
