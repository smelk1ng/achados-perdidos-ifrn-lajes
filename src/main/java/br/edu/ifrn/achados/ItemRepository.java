package br.edu.ifrn.achados;
import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.util.*;
public interface ItemRepository extends JpaRepository<Item,Long> {
 @Query(value="SELECT i.*, u.nome AS contato_nome, u.telefone AS contato_telefone FROM itens i LEFT JOIN usuarios u ON u.matricula=i.usuario_matricula WHERE (:busca='' OR i.titulo ILIKE '%'||:busca||'%' OR i.descricao ILIKE '%'||:busca||'%' OR i.local ILIKE '%'||:busca||'%') AND (:categoria='' OR i.categoria=:categoria) AND (:tipo='' OR i.tipo=:tipo) ORDER BY i.criado_em DESC",nativeQuery=true) List<Map<String,Object>> pesquisar(@Param("busca") String busca,@Param("categoria") String categoria,@Param("tipo") String tipo);
 List<Item> findByUsuarioMatriculaOrderByIdDesc(String matricula);
 long countByStatus(String status);
 List<Item> findByUsuarioMatricula(String matricula);
}
