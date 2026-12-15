package br.edu.ifrn.achados;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="itens")
public class Item {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=120) private String titulo;
 @Column(nullable=false,columnDefinition="text") private String descricao;
 @Column(nullable=false,length=60) private String categoria;
 @Column(nullable=false,length=20) private String tipo;
 @Column(name="local",nullable=false,length=120) private String local;
 @Column(nullable=false,length=20) private String status="aberto";
 @Column(name="imagem_url") private String imagemUrl;
 @Column(name="usuario_matricula",nullable=false,length=20) private String usuarioMatricula;
 @Column(name="criado_em",insertable=false,updatable=false) private LocalDateTime criadoEm;
 public Long getId(){return id;} public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;}
 public String getDescricao(){return descricao;} public void setDescricao(String v){descricao=v;}
 public String getCategoria(){return categoria;} public void setCategoria(String v){categoria=v;}
 public String getTipo(){return tipo;} public void setTipo(String v){tipo=v;}
 public String getLocal(){return local;} public void setLocal(String v){local=v;}
 public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public String getImagemUrl(){return imagemUrl;} public void setImagemUrl(String v){imagemUrl=v;}
 public String getUsuarioMatricula(){return usuarioMatricula;} public void setUsuarioMatricula(String v){usuarioMatricula=v;}
 public LocalDateTime getCriadoEm(){return criadoEm;}
}
