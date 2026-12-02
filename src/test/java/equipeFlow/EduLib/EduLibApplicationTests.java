package equipeFlow.EduLib;

import equipeFlow.EduLib.Models.AlunoModel;
import equipeFlow.EduLib.Models.LivroModel;
import equipeFlow.EduLib.Repositories.AlunoRepository;
import equipeFlow.EduLib.Repositories.livroRespository;
import equipeFlow.EduLib.Utils.IdPublico;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "auth.aluno.usuario=2026001",
        "auth.aluno.senha=senha-aluno-apenas-teste",
        "auth.bibliotecario.usuario=bibliotecario",
        "auth.bibliotecario.senha=senha-bibliotecario-apenas-teste",
        "spring.datasource.url=jdbc:h2:mem:edulib-security-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false"
})
class EduLibApplicationTests {
    @LocalServerPort int port;
    @Autowired JsonMapper json;
    @Autowired JwtEncoder encoder;
    @Autowired JwtDecoder decoder;
    @Autowired AlunoRepository alunos;
    @Autowired livroRespository livros;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> request(String method, String path, String body, String token) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json");
        return client.send(builder.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private String login(String usuario, String senha) throws Exception {
        var response = request("POST", "/api/v1/auth/login",
                json.writeValueAsString(new equipeFlow.EduLib.DTOs.LoginDTO(usuario, senha)), null);
        assertEquals(200, response.statusCode(), response.body());
        JsonNode body = json.readTree(response.body());
        assertEquals("Bearer", body.path("token_type").asText());
        assertEquals(900, body.path("expires_in").asInt());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElse(""));
        return body.path("access_token").asText();
    }

    private void unauthorized(HttpResponse<String> response) throws Exception {
        assertEquals(401, response.statusCode(), response.body());
        JsonNode body = json.readTree(response.body());
        assertEquals("NAO_AUTORIZADO", body.path("codigo_erro").asText());
        assertFalse(body.path("mensagem").asText().isBlank());
        Instant.parse(body.path("timestamp").asText());
    }

    @Test void contextLoads() {}

    @Test void loginValidoEConsultaProtegida() throws Exception {
        String token = login("2026001", "senha-aluno-apenas-teste");
        Jwt jwt = decoder.decode(token);
        assertEquals("2026001", jwt.getSubject());
        assertEquals(List.of("ROLE_ALUNO"), jwt.getClaimAsStringList("roles"));
        assertEquals(200, request("GET", "/api/v1/livros", null, token).statusCode());
    }

    @Test void loginBibliotecario() throws Exception {
        String token = login("bibliotecario", "senha-bibliotecario-apenas-teste");
        assertEquals(List.of("ROLE_BIBLIOTECARIO"), decoder.decode(token).getClaimAsStringList("roles"));
    }

    @Test void loginInvalido() throws Exception {
        unauthorized(request("POST", "/api/v1/auth/login",
                "{\"usuario\":\"2026001\",\"senha\":\"errada\"}", null));
    }

    @Test void semToken() throws Exception {
        unauthorized(request("GET", "/api/v1/livros", null, null));
        unauthorized(request("POST", "/api/v1/emprestimos", "{}", null));
        unauthorized(request("PUT", "/api/v1/emprestimos/EMP-1/devolucao", "{}", null));
    }

    @Test void tokenAdulterado() throws Exception {
        String token = login("2026001", "senha-aluno-apenas-teste");
        int pos = token.lastIndexOf('.') + 1;
        String adulterado = token.substring(0, pos) + (token.charAt(pos) == 'A' ? 'B' : 'A') + token.substring(pos + 1);
        unauthorized(request("GET", "/api/v1/livros", null, adulterado));
    }

    @Test void tokenExpirado() throws Exception {
        Instant agora = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("edulib").subject("2026001")
                .issuedAt(agora.minusSeconds(1800)).expiresAt(agora.minusSeconds(120))
                .claim("roles", List.of("ROLE_ALUNO")).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        unauthorized(request("GET", "/api/v1/livros", null, token));
    }

    @Test void emprestimoComTokenValido() throws Exception {
        alunos.findByMatricula("2026001").orElseGet(() -> {
            AlunoModel aluno = new AlunoModel();
            aluno.setMatricula("2026001");
            aluno.setNome_aluno("Maria Souza");
            return alunos.save(aluno);
        });
        LivroModel livro = new LivroModel();
        livro.setTitulo("SOA - teste de seguranca");
        livro.setAutor("Teste");
        livro.setIsbn("TESTE-SEG-001");
        livro.setExemplaresDisponiveis(2);
        livro = livros.save(livro);
        String token = login("2026001", "senha-aluno-apenas-teste");
        var body = json.createObjectNode().put("aluno_matricula", "2026001")
                .put("aluno_nome", "Maria Souza").put("livro_id", IdPublico.formatarLivro(livro.getIdLivro()));
        var response = request("POST", "/api/v1/emprestimos", body.toString(), token);
        assertEquals(201, response.statusCode(), response.body());
        assertTrue(json.readTree(response.body()).path("id_emprestimo").asText().startsWith("EMP-"));
    }

    @Test void swaggerPublicoEComBearer() throws Exception {
        var response = request("GET", "/v3/api-docs", null, null);
        assertEquals(200, response.statusCode(), response.body());
        JsonNode spec = json.readTree(response.body());
        assertEquals("bearer", spec.at("/components/securitySchemes/bearerAuth/scheme").asText());
        assertTrue(spec.at("/paths/~1api~1v1~1livros/get/security/0/bearerAuth").isArray());
        assertTrue(spec.at("/paths/~1api~1v1~1auth~1login/post/security").isMissingNode());
    }

    @Test void metodoInvalidoComToken() throws Exception {
        String token = login("2026001", "senha-aluno-apenas-teste");
        var response = request("DELETE", "/api/v1/livros", null, token);
        assertEquals(405, response.statusCode(), response.body());
        assertEquals("METODO_NAO_PERMITIDO", json.readTree(response.body()).path("codigo_erro").asText());
    }

    @Test void acessoForaDaApiNegado() throws Exception {
        String token = login("2026001", "senha-aluno-apenas-teste");
        var response = request("GET", "/h2-console", null, token);
        assertEquals(403, response.statusCode(), response.body());
        JsonNode body = json.readTree(response.body());
        assertEquals("ACESSO_NEGADO", body.path("codigo_erro").asText());
        Instant.parse(body.path("timestamp").asText());
    }

    private void forbidden(HttpResponse<String> response) throws Exception {
        assertEquals(403, response.statusCode(), response.body());
        assertEquals("ACESSO_NEGADO", json.readTree(response.body()).path("codigo_erro").asText());
    }

    @Test void autorizacaoPorProprietarioEPerfil() throws Exception {
        AlunoModel titular = alunos.findByMatricula("2026001").orElseGet(() -> {
            AlunoModel a = new AlunoModel();
            a.setMatricula("2026001");
            a.setNome_aluno("Maria Souza");
            return alunos.save(a);
        });
        AlunoModel outro = alunos.findByMatricula("2026002").orElseGet(() -> {
            AlunoModel a = new AlunoModel();
            a.setMatricula("2026002");
            a.setNome_aluno("Carlos Lima");
            return alunos.save(a);
        });
        LivroModel livro = new LivroModel();
        livro.setTitulo("Teste de autorizacao");
        livro.setAutor("Teste");
        livro.setIsbn("TESTE-BOLA");
        livro.setExemplaresDisponiveis(4);
        livro = livros.save(livro);
        String aluno = login("2026001", "senha-aluno-apenas-teste");
        String bibliotecario = login("bibliotecario", "senha-bibliotecario-apenas-teste");
        String proprio = json.createObjectNode().put("aluno_matricula", titular.getMatricula())
                .put("aluno_nome", titular.getNome_aluno())
                .put("livro_id", IdPublico.formatarLivro(livro.getIdLivro())).toString();
        String terceiro = json.createObjectNode().put("aluno_matricula", outro.getMatricula())
                .put("aluno_nome", outro.getNome_aluno())
                .put("livro_id", IdPublico.formatarLivro(livro.getIdLivro())).toString();

        forbidden(request("POST", "/api/v1/emprestimos", terceiro, aluno));
        assertEquals(4, livros.findById(livro.getIdLivro()).orElseThrow().getExemplaresDisponiveis());
        forbidden(request("GET", "/api/v1/emprestimos/aluno/2026002", null, aluno));
        assertEquals(200, request("GET", "/api/v1/emprestimos/aluno/2026001", null, aluno).statusCode());

        var criacaoPropria = request("POST", "/api/v1/emprestimos", proprio, aluno);
        assertEquals(201, criacaoPropria.statusCode(), criacaoPropria.body());
        String idProprio = json.readTree(criacaoPropria.body()).path("id_emprestimo").asText();
        var criacaoTerceiro = request("POST", "/api/v1/emprestimos", terceiro, bibliotecario);
        assertEquals(201, criacaoTerceiro.statusCode(), criacaoTerceiro.body());
        String idTerceiro = json.readTree(criacaoTerceiro.body()).path("id_emprestimo").asText();

        String devolucao = json.createObjectNode()
                .put("data_devolucao_real", java.time.LocalDate.now().toString()).toString();
        forbidden(request("PUT", "/api/v1/emprestimos/" + idTerceiro + "/devolucao", devolucao, aluno));
        assertEquals(2, livros.findById(livro.getIdLivro()).orElseThrow().getExemplaresDisponiveis());
        var historico = request("GET", "/api/v1/emprestimos/aluno/2026002", null, bibliotecario);
        assertEquals(200, historico.statusCode(), historico.body());
        boolean ativo = false;
        for (JsonNode e : json.readTree(historico.body())) {
            if (idTerceiro.equals(e.path("id_emprestimo").asText())) {
                ativo = "ATIVO".equals(e.path("status").asText());
            }
        }
        assertTrue(ativo, "Tentativa proibida nao deve alterar o emprestimo");
        assertEquals(200, request("PUT", "/api/v1/emprestimos/" + idProprio + "/devolucao", devolucao, aluno).statusCode());
        assertEquals(200, request("PUT", "/api/v1/emprestimos/" + idTerceiro + "/devolucao", devolucao, bibliotecario).statusCode());
        assertEquals(4, livros.findById(livro.getIdLivro()).orElseThrow().getExemplaresDisponiveis());
    }

    @Test void preflightCorsSemToken() throws Exception {
        var preflight = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/emprestimos"))
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Content-Type, Authorization")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        var response = client.send(preflight, HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() == 200 || response.statusCode() == 204, response.body());
        assertEquals("http://localhost:3000", response.headers().firstValue("Access-Control-Allow-Origin").orElse(""));
        assertTrue(response.headers().firstValue("Access-Control-Allow-Methods").orElse("").contains("POST"));
        assertTrue(response.headers().firstValue("Access-Control-Allow-Headers").orElse("").toLowerCase(java.util.Locale.ROOT).contains("authorization"));
    }

    @Test void corsRejeitaOrigemNaoAutorizada() throws Exception {
        var preflight = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/emprestimos"))
                .header("Origin", "https://origem-nao-autorizada.example")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Authorization")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        var response = client.send(preflight, HttpResponse.BodyHandlers.ofString());
        assertEquals(403, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Access-Control-Allow-Origin").isEmpty());
    }
}
