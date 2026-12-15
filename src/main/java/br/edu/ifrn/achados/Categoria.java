package br.edu.ifrn.achados;
import jakarta.persistence.*;
@Entity @Table(name="categorias")
public class Categoria { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false,unique=true,length=60) private String nome; public Long getId(){return id;} public String getNome(){return nome;} public void setNome(String n){nome=n;} }
