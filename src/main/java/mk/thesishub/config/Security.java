package mk.thesishub.config;

import mk.thesishub.repository.AccountRepo;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

@Configuration
public class Security {
    @Bean
    BCryptPasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService accounts(
            AccountRepo users,
            mk.thesishub.repository.MentorRepo mentors,
            @org.springframework.beans.factory.annotation.Value("${thesishub.sample-workflows:false}")
            boolean sampleWorkflows) {
        return email -> {
            var u =
                    users
                            .findByEmailIgnoreCase(email.strip())
                            .filter(a -> a.active && a.passwordHash != null)
                            .filter(
                                    a -> mentors.findById(a.id)
                                            .map(m -> (sampleWorkflows || !m.sample) && m.source == null).orElse(true))
                            .orElseThrow(() -> new UsernameNotFoundException("Невалидна сметка"));
            return User.withUsername(u.id.toString()).password(u.passwordHash).roles(u.role).build();
        };
    }

    @Bean
    SecurityFilterChain chain(
            HttpSecurity http,
            org.springframework.beans.factory.ObjectProvider<mk.thesishub.service.DraftService> drafts)
            throws Exception {
        var success = new SavedRequestAwareAuthenticationSuccessHandler();
        success.setDefaultTargetUrl("/dashboard");
        return http.authorizeHttpRequests(
                        a ->
                                a.requestMatchers("/admin/**")
                                        .hasRole("ADMIN")
                                        .requestMatchers("/mentor/**")
                                        .hasRole("MENTOR")
                                        .requestMatchers("/student/**")
                                        .hasRole("STUDENT")
                                        .requestMatchers("/ai/**")
                                        .hasAnyRole("STUDENT", "MENTOR")
                                        .requestMatchers("/dashboard", "/password")
                                        .authenticated()
                                        .anyRequest()
                                        .permitAll())
                .formLogin(
                        f ->
                                f.loginPage("/login")
                                        .successHandler(
                                                (req, res, auth) -> {
                                                    var s = req.getSession();
                                                    var target = s.getAttribute("guideReturn");
                                                    s.removeAttribute("guideReturn");
                                                    if (auth.getAuthorities().stream()
                                                            .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"))) {
                                                        if (s.getAttribute("guestDraft")
                                                                instanceof mk.thesishub.service.DraftService.Draft d) {
                                                            drafts.getObject().create(Long.valueOf(auth.getName()), d);
                                                            s.removeAttribute("guestDraft");
                                                        }
                                                        if (target instanceof String path) {
                                                            res.sendRedirect(path);
                                                            return;
                                                        }
                                                    }
                                                    success.onAuthenticationSuccess(req, res, auth);
                                                })
                                        .permitAll())
                .logout(l -> l.logoutSuccessUrl("/"))
                .build();
    }
}
