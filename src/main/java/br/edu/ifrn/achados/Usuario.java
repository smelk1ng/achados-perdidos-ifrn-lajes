package br.edu.ifrn.achados;
import jakarta.persistence.*;
@Entity @Table(name="usuarios")
public class Usuario {
 @Id @Column(length=20) private String matricula;
 @Column(nullable=false,length=120) private String nome;
 @Column(nullable=false) private String senha;
 @Column(nullable=false,length=30) private String role="aluno";
 @Column(length=11) private String telefone;
 public String getMatricula(){return matricula;} public void setMatricula(String v){matricula=v;}
 public String getNome(){return nome;} public void setNome(String v){nome=v;}
 public String getSenha(){return senha;} public void setSenha(String v){senha=v;}
 public String getRole(){return role;} public void setRole(String v){role=v;}
 public String getTelefone(){return telefone;} public void setTelefone(String v){telefone=v;}
}
