package br.edu.ifrn.achados;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private ItemRepository itens;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private PasswordEncoder encoder;

    private Map<String, Object> pub(Usuario u) {
        return Map.of(
                "nome", u.getNome(),
                "matricula", u.getMatricula(),
                "role", role(u.getRole()),
                "telefone", u.getTelefone() == null ? "" : u.getTelefone()
        );
    }

    private String role(String r) {
        if (r == null) return "aluno";
        r = r.toLowerCase();
        if (r.equals("admin") || r.equals("administrador") || r.equals("administradora")) {
            return "administrador";
        }
        return r.equals("servidor") ? "servidor" : "aluno";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> user(HttpSession s) {
        Object o = s.getAttribute("user");
        return o instanceof Map ? (Map<String, Object>) o : null;
    }

    private ResponseEntity<Map<String, Object>> err(int status, String msg) {
        return ResponseEntity.status(status).body(Map.of("error", msg));
    }

    private Usuario logged(HttpSession s) {
        Map<String, Object> u = user(s);
        return u == null ? null : usuarios.findById(String.valueOf(u.get("matricula"))).orElse(null);
    }

    private ResponseEntity<Map<String, Object>> authErr() {
        return err(401, "Faça login para continuar.");
    }

    private String phone(String v) {
        if (v == null) return null;
        String d = v.replaceAll("\\D", "");
        return d.matches("^[1-9][0-9]{9,10}$") ? d : null;
    }

    private String savePhoto(MultipartFile f) throws Exception {
        if (f == null || f.isEmpty()) return null;

        String type = f.getContentType();
        if (!Set.of("image/jpeg", "image/png", "image/webp").contains(type)) {
            throw new IllegalArgumentException("Envie uma foto JPG, PNG ou WebP.");
        }

        String ext = type.equals("image/jpeg") ? "jpg" : type.equals("image/png") ? "png" : "webp";
        Path dir = Paths.get("uploads");
        Files.createDirectories(dir);

        String name = UUID.randomUUID() + "." + ext;
        Files.write(dir.resolve(name), f.getBytes());
        return "/uploads/" + name;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("ok", true, "database", "connected");
    }

    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> b) {
        String nome = Optional.ofNullable(b.get("nome")).orElse("").trim().replaceAll("\\s+", " ");
        String mat = Optional.ofNullable(b.get("matricula")).orElse("").trim();
        String senha = Optional.ofNullable(b.get("senha")).orElse("");
        String tel = phone(b.get("telefone"));

        if (tel == null) return err(400, "Informe um WhatsApp válido com DDD (10 ou 11 dígitos).");
        if (nome.length() < 3 || nome.length() > 120) return err(400, "Informe um nome entre 3 e 120 caracteres.");
        if (!mat.matches("[0-9]{5,20}")) return err(400, "A matrícula deve conter de 5 a 20 dígitos.");
        if (senha.length() < 8 || senha.getBytes().length > 72) return err(400, "Use uma senha de 8 a 72 bytes.");
        if (usuarios.existsById(mat)) return err(409, "Esta matrícula já está cadastrada.");

        Usuario u = new Usuario();
        u.setNome(nome);
        u.setMatricula(mat);
        u.setSenha(encoder.encode(senha));
        u.setRole("aluno");
        u.setTelefone(tel);
        usuarios.save(u);

        return ResponseEntity.status(201).body(Map.of(
                "message", "Conta criada! Agora entre com sua matrícula e senha.",
                "user", pub(u)
        ));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> b, HttpSession s) {
        String mat = b.getOrDefault("matricula", "").trim();
        String senha = b.getOrDefault("senha", "");

        Usuario u = usuarios.findById(mat).orElse(null);
        if (u == null) return err(401, "Matrícula ou senha incorreta.");

        boolean ok = u.getSenha().startsWith("$2")
                ? encoder.matches(senha, u.getSenha())
                : senha.equals(u.getSenha());

        if (!ok) return err(401, "Matrícula ou senha incorreta.");

        if (!u.getSenha().startsWith("$2")) {
            u.setSenha(encoder.encode(senha));
            usuarios.save(u);
        }

        s.setAttribute("user", pub(u));
        return ResponseEntity.ok(Map.of("user", pub(u)));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<?> logout(HttpSession s) {
        s.invalidate();
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(HttpSession s) {
        Usuario u = logged(s);
        if (u == null) return Collections.singletonMap("user", null);
        s.setAttribute("user", pub(u));
        return Map.of("user", pub(u));
    }

    @PutMapping("/profile")
    public ResponseEntity<?> profile(@RequestBody Map<String, String> b, HttpSession s) {
        Usuario u = logged(s);
        if (u == null) return authErr();

        String tel = phone(b.get("telefone"));
        if (tel == null) return err(400, "Informe um WhatsApp válido com DDD.");

        u.setTelefone(tel);
        usuarios.save(u);
        s.setAttribute("user", pub(u));
        return ResponseEntity.ok(Map.of("user", pub(u), "message", "Número atualizado."));
    }

    @PutMapping("/profile/password")
    public ResponseEntity<?> password(@RequestBody Map<String, String> b, HttpSession s) {
        Usuario u = logged(s);
        if (u == null) return authErr();

        String atual = b.getOrDefault("senha_atual", "");
        String nova = b.getOrDefault("nova_senha", "");

        if (nova.length() < 8 || nova.getBytes().length > 72) {
            return err(400, "A nova senha deve ter de 8 a 72 bytes.");
        }

        boolean ok = u.getSenha().startsWith("$2")
                ? encoder.matches(atual, u.getSenha())
                : atual.equals(u.getSenha());

        if (!ok) return err(401, "Senha atual incorreta.");
        if (atual.equals(nova)) return err(400, "A nova senha deve ser diferente da atual.");

        u.setSenha(encoder.encode(nova));
        usuarios.save(u);
        return ResponseEntity.ok(Map.of("message", "Senha alterada com sucesso."));
    }

    @GetMapping("/admin/users")
    public ResponseEntity<?> listUsers(HttpSession s) {
        Usuario me = logged(s);
        if (me == null) return authErr();
        if (!role(me.getRole()).equals("administrador")) {
            return err(403, "Acesso exclusivo de administradores.");
        }

        List<Map<String, Object>> out = usuarios.findAll().stream()
                .sorted(Comparator.comparing(Usuario::getNome))
                .map(this::pub)
                .toList();

        return ResponseEntity.ok(Map.of("users", out));
    }

    @PutMapping("/admin/users/{matricula}")
    @Transactional
    public ResponseEntity<?> editUser(@PathVariable String matricula, @RequestBody Map<String, String> b, HttpSession s) {
        Usuario me = logged(s);
        if (me == null) return authErr();
        if (!role(me.getRole()).equals("administrador")) {
            return err(403, "Acesso exclusivo de administradores.");
        }

        Usuario u = usuarios.findById(matricula).orElse(null);
        if (u == null) return err(404, "Conta não encontrada.");
        if (role(u.getRole()).equals("administrador")) {
            return err(403, "O cargo de contas administradoras não pode ser alterado nesta tela.");
        }

        String nova = b.getOrDefault("matricula", "").trim();
        String nome = b.getOrDefault("nome", "").trim();
        String tel = phone(b.get("telefone"));
        String cargo = b.getOrDefault("role", "");

        if (!cargo.equals("aluno") && !cargo.equals("servidor")) {
            return err(400, "Escolha Aluno ou Servidor.");
        }
        if (nome.length() < 3 || nome.length() > 120 || !nova.matches("[0-9]{5,20}") || tel == null) {
            return err(400, "Informe nome, matrícula e WhatsApp válidos.");
        }
        if (!matricula.equals(nova) && usuarios.existsById(nova)) {
            return err(409, "Essa matrícula já está cadastrada.");
        }

        if (!matricula.equals(nova)) {
            for (Item i : itens.findByUsuarioMatricula(matricula)) {
                i.setUsuarioMatricula(nova);
                itens.save(i);
            }
            usuarios.delete(u);
            u.setMatricula(nova);
        }

        u.setNome(nome);
        u.setTelefone(tel);
        u.setRole(cargo);
        usuarios.save(u);
        return ResponseEntity.ok(Map.of("user", pub(u)));
    }

    @DeleteMapping("/admin/users/{matricula}")
    @Transactional
    public ResponseEntity<?> deleteUser(@PathVariable String matricula, HttpSession s) {
        Usuario me = logged(s);
        if (me == null) return authErr();
        if (!role(me.getRole()).equals("administrador")) {
            return err(403, "Acesso exclusivo de administradores.");
        }
        if (matricula.equals(me.getMatricula())) {
            return err(400, "Você não pode excluir sua própria conta.");
        }

        itens.deleteAll(itens.findByUsuarioMatricula(matricula));
        if (!usuarios.existsById(matricula)) return err(404, "Conta não encontrada.");

        usuarios.deleteById(matricula);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/categories")
    public Map<String, Object> categories() {
        return Map.of("categories", categorias.findAllByOrderByNomeAsc().stream()
                .map(c -> Map.of("id", c.getId(), "nome", c.getNome()))
                .toList());
    }

    @PostMapping("/categories")
    public ResponseEntity<?> addCategory(@RequestBody Map<String, String> b, HttpSession s) {
        Usuario u = logged(s);
        if (u == null) return authErr();
        if (!Set.of("administrador", "servidor").contains(role(u.getRole()))) {
            return err(403, "Você não tem permissão para esta ação.");
        }

        String n = b.getOrDefault("nome", "").trim().replaceAll("\\s+", " ");
        if (n.length() < 2 || n.length() > 60) {
            return err(400, "A categoria deve ter entre 2 e 60 caracteres.");
        }
        if (categorias.findByNome(n).isPresent()) {
            return err(409, "Esta categoria já existe.");
        }

        Categoria c = new Categoria();
        c.setNome(n);
        c = categorias.save(c);
        return ResponseEntity.status(201).body(Map.of("category", Map.of("id", c.getId(), "nome", c.getNome())));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<?> deleteCategory(@PathVariable Long id, HttpSession s) {
        Usuario u = logged(s);
        if (u == null) return authErr();
        if (!Set.of("administrador", "servidor").contains(role(u.getRole()))) {
            return err(403, "Você não tem permissão para esta ação.");
        }

        Categoria c = categorias.findById(id).orElse(null);
        if (c == null || itens.findAll().stream().anyMatch(i -> i.getCategoria().equals(c.getNome()))) {
            return err(409, "Categoria não encontrada ou já utilizada por anúncios.");
        }

        categorias.delete(c);
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/items")
    public Map<String, Object> listItems(
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "") String categoria,
            @RequestParam(defaultValue = "") String tipo) {
        return Map.of(
                "items", itens.pesquisar(busca, categoria, tipo),
                "delivered", itens.countByStatus("entregue")
        );
    }

    @PostMapping(value = "/items", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> addItem(
            @RequestParam Map<String, String> b,
            @RequestPart(required = false) MultipartFile foto,
            HttpSession s) throws Exception {
        Usuario u = logged(s);
        if (u == null) return authErr();
        if (!Set.of("administrador", "aluno").contains(role(u.getRole()))) {
            return err(403, "Você não tem permissão para esta ação.");
        }

        String titulo = b.get("titulo");
        String desc = b.get("descricao");
        String cat = b.get("categoria");
        String tipo = b.get("tipo");
        String local = b.get("local");

        if (titulo == null || desc == null || cat == null || tipo == null || local == null) {
            return err(400, "Preencha título, descrição, categoria, tipo e local.");
        }
        if (!Set.of("perdido", "encontrado").contains(tipo)) {
            return err(400, "Tipo inválido.");
        }
        if (categorias.findByNome(cat).isEmpty()) {
            return err(400, "Selecione uma categoria válida.");
        }

        Item i = new Item();
        i.setTitulo(titulo);
        i.setDescricao(desc);
        i.setCategoria(cat);
        i.setTipo(tipo);
        i.setLocal(local);
        i.setUsuarioMatricula(u.getMatricula());
        i.setImagemUrl(savePhoto(foto));

        return ResponseEntity.status(201).body(Map.of("item", itens.save(i)));
    }

    @PutMapping(value = "/items/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> editItem(
            @PathVariable Long id,
            @RequestParam Map<String, String> b,
            @RequestPart(required = false) MultipartFile foto,
            HttpSession s) throws Exception {
        Usuario u = logged(s);
        if (u == null) return authErr();
        if (!Set.of("administrador", "servidor").contains(role(u.getRole()))) {
            return err(403, "Você não tem permissão para esta ação.");
        }

        Item i = itens.findById(id).orElse(null);
        if (i == null) return err(404, "Anúncio não encontrado.");

        String cat = b.get("categoria");
        String tipo = b.get("tipo");
        String status = b.get("status");

        if (!Set.of("perdido", "encontrado").contains(tipo) || !Set.of("aberto", "entregue").contains(status)) {
            return err(400, "Tipo ou situação inválida.");
        }
        if (categorias.findByNome(cat).isEmpty()) {
            return err(400, "Selecione uma categoria válida.");
        }

        i.setTitulo(b.get("titulo"));
        i.setDescricao(b.get("descricao"));
        i.setCategoria(cat);
        i.setTipo(tipo);
        i.setLocal(b.get("local"));
        i.setStatus(status);

        String photo = savePhoto(foto);
        if (photo != null) {
            i.setImagemUrl(photo);
        }

        return ResponseEntity.ok(Map.of("item", itens.save(i)));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Long id, HttpSession s) {
        Usuario u = logged(s);
        if (u == null) return authErr();

        Item i = itens.findById(id).orElse(null);
        if (i == null) return err(404, "Anúncio não encontrado.");

        if (role(u.getRole()).equals("aluno") && !i.getUsuarioMatricula().equals(u.getMatricula())) {
            return err(403, "Alunos só podem excluir os próprios anúncios.");
        }

        itens.delete(i);
        return ResponseEntity.ok(Map.of("ok", true));
    }
}