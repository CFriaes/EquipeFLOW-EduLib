package equipeFlow.EduLib.Security;

import equipeFlow.EduLib.Erro.AcessoNegadoException;
import org.springframework.security.core.Authentication;

/** Confere a matrícula do titular contra a identidade autenticada, não contra dados enviados pelo cliente. */
public final class AutorizacaoEmprestimo {
    private AutorizacaoEmprestimo() {}

    public static void verificar(Authentication autenticacao, String matriculaTitular) {
        if (autenticacao == null || !autenticacao.isAuthenticated()) {
            throw new AcessoNegadoException();
        }
        boolean bibliotecario = autenticacao.getAuthorities().stream()
                .anyMatch(a -> "ROLE_BIBLIOTECARIO".equals(a.getAuthority()));
        boolean aluno = autenticacao.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ALUNO".equals(a.getAuthority()));
        if (bibliotecario || (aluno && autenticacao.getName().equals(matriculaTitular))) {
            return;
        }
        throw new AcessoNegadoException();
    }
}
