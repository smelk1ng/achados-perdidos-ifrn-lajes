package br.edu.ifrn.achados;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface CategoriaRepository extends JpaRepository<Categoria,Long> { Optional<Categoria> findByNome(String nome); List<Categoria> findAllByOrderByNomeAsc(); }
