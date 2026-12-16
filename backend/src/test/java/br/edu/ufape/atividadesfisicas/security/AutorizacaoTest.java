package br.edu.ufape.atividadesfisicas.security;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;
import br.edu.ufape.atividadesfisicas.repository.UsuarioRepository;

@SpringBootTest
class AutorizacaoTest {

	@Autowired
	private WebApplicationContext contexto;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Value("${app.jwt.segredo}")
	private String segredo;

	private MockMvc mockMvc;

	@BeforeEach
	void configurar() {
		mockMvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
	}

	private String emailUnico() {
		return UUID.randomUUID() + "@email.com";
	}

	private Usuario novoUsuario(Papel papel) {
		return usuarioRepository.save(new Usuario("Teste", emailUnico(), passwordEncoder.encode("Senha@123"), papel));
	}

	private String bearer(Usuario usuario) {
		return "Bearer " + jwtService.gerarToken(usuario);
	}

	private String cadastroJson(String email, String senha) {
		return "{\"nome\":\"Ana\",\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";
	}

	@Test
	void cadastroEhPublicoECriaUmUsuarioComPapelUser() throws Exception {
		String email = emailUnico();

		mockMvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastroJson(email, "Senha@123")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.papel").value("USER"));
	}

	@Test
	void cadastroSalvaASenhaCriptografada() throws Exception {
		String email = emailUnico();

		mockMvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastroJson(email, "Senha@123")))
				.andExpect(status().isCreated());

		String senhaSalva = usuarioRepository.findByEmail(email).orElseThrow().getPassword();
		assertNotEquals("Senha@123", senhaSalva);
		assertTrue(passwordEncoder.matches("Senha@123", senhaSalva));
	}

	@Test
	void cadastroComSenhaFracaRetorna400() throws Exception {
		mockMvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastroJson(emailUnico(), "senha123")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.senha").exists());
	}

	@Test
	void cadastroComEmailInvalidoRetorna400() throws Exception {
		mockMvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastroJson("ana@email", "Senha@123")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.email").value("Informe um e-mail válido."));
	}

	@Test
	void cadastroComEmailJaUsadoRetorna409() throws Exception {
		String email = emailUnico();
		mockMvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastroJson(email, "Senha@123")))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastroJson(email, "Senha@123")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem").value("Já existe uma conta cadastrada com este e-mail."));
	}

	@Test
	void cadastroPublicoNaoCriaUsuarioAdmin() throws Exception {
		String email = emailUnico();

		mockMvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"Ana\",\"email\":\"" + email + "\",\"senha\":\"Senha@123\",\"papel\":\"ADMIN\"}"));

		assertNotEquals(Papel.ADMIN, usuarioRepository.findByEmail(email).map(usuario -> usuario.getPapel()).orElse(Papel.USER));
	}

	@Test
	void loginDoAdministradorInicialRetornaUmTokenDeUmaHora() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin@atividadesfisicas.com\",\"senha\":\"Admin@123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.expiraEmMs").value(3600000))
				.andExpect(jsonPath("$.usuario.papel").value("ADMIN"));
	}

	@Test
	void loginComSenhaIncorretaRetorna401() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin@atividadesfisicas.com\",\"senha\":\"errada\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
	}

	@Test
	void loginComEmailInexistenteRetornaAMesmaMensagem() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + emailUnico() + "\",\"senha\":\"Senha@123\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
	}

	@Test
	void rotaProtegidaSemTokenRetorna401() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rotaProtegidaComTokenInvalidoRetorna401() throws Exception {
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer token-invalido"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rotaProtegidaComTokenExpiradoRetorna401() throws Exception {
		String tokenExpirado = new JwtService(segredo, -1_000).gerarToken(novoUsuario(Papel.USER));

		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenExpirado))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rotaProtegidaComTokenValidoRetornaOUsuarioLogado() throws Exception {
		mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(novoUsuario(Papel.USER))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.papel").value("USER"));
	}

	@Test
	void areaAdministrativaComUsuarioComumRetorna403() throws Exception {
		mockMvc.perform(get("/api/admin/usuarios").header("Authorization", bearer(novoUsuario(Papel.USER))))
				.andExpect(status().isForbidden());
	}

	@Test
	void areaAdministrativaComAdminRetorna200() throws Exception {
		mockMvc.perform(get("/api/admin/usuarios").header("Authorization", bearer(novoUsuario(Papel.ADMIN))))
				.andExpect(status().isOk());
	}

	@Test
	void adminAlteraOPapelDeOutroUsuario() throws Exception {
		Usuario usuario = novoUsuario(Papel.USER);

		mockMvc.perform(patch("/api/admin/usuarios/" + usuario.getId() + "/papel")
				.header("Authorization", bearer(novoUsuario(Papel.ADMIN)))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"papel\":\"ADMIN\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.papel").value("ADMIN"));
	}

	@Test
	void adminNaoAlteraOProprioPapel() throws Exception {
		Usuario admin = novoUsuario(Papel.ADMIN);

		mockMvc.perform(patch("/api/admin/usuarios/" + admin.getId() + "/papel")
				.header("Authorization", bearer(admin))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"papel\":\"USER\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("Você não pode alterar o seu próprio papel."));
	}
}
