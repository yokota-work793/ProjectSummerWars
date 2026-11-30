// 担当：山川さん（ログイン）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * ログインと、役割ごとに使える API。
 * ・ログインする人は account/AccountService（表 app_user。ユーザー名＝メールアドレス）。ADMIN_USER / ADMIN_PASSWORD の人も「管理」で入れる
 * ・役割：ADMIN＝管理 / SR＝社労士 / ACCOUNTING＝経理。社員・設定・ログインする人・給与計算の取込と送信は「管理」だけ
 * 画面（React）からは POST /api/login（username・password）でログインし、/api/** はログインが必要。
 * 安全対策（CSRF）の値は Cookie「XSRF-TOKEN」で渡し、React がヘッダー「X-XSRF-TOKEN」で送り返す。
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a
                    .requestMatchers("/api/login", "/actuator/health").permitAll()
                    .requestMatchers("/api/me", "/api/me/**").authenticated()
                    .requestMatchers(HttpMethod.GET, "/api/monthly", "/api/monthly/csv").authenticated()   // 給与計算を見る：全員
                    .requestMatchers(HttpMethod.POST, "/api/payroll/calc").authenticated()                 // 明細の計算（見るだけ）：全員
                    .requestMatchers(HttpMethod.POST, "/api/payroll/notify").authenticated()               // 段階が変わったお知らせメール：全員（社労士の承認も送る）
                    .requestMatchers("/api/employees/**", "/api/settings/**", "/api/users/**", "/api/monthly/**").hasRole("ADMIN")
                    .requestMatchers("/api/**").hasRole("ADMIN")
                    .anyRequest().permitAll())   // React の画面ファイル（ログイン前にも表示する）
            .csrf(c -> c.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .formLogin(f -> f.loginPage("/login").loginProcessingUrl("/api/login")
                    .successHandler((req, res, auth) -> res.setStatus(HttpStatus.OK.value()))
                    .failureHandler((req, res, ex) -> res.setStatus(HttpStatus.UNAUTHORIZED.value()))
                    .permitAll())
            .logout(l -> l.logoutUrl("/api/logout")
                    .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpStatus.OK.value())))
            .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), new AntPathRequestMatcher("/api/**"))
                    .accessDeniedHandler((req, res, ex) -> {   // 役割が足りない：403 と画面に出す文
                        res.setStatus(HttpStatus.FORBIDDEN.value());
                        res.setContentType("application/json;charset=UTF-8");
                        res.getWriter().write("{\"message\":\"この操作はできません（役割が違います）\",\"errors\":{}}");
                    }));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return PasswordEncoderFactories.createDelegatingPasswordEncoder(); }

    /** 毎回 CSRF の値を作って Cookie に入れる（React が読めるように） */
    static final class CsrfCookieFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            CsrfToken token = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
            if (token != null) token.getToken();
            chain.doFilter(req, res);
        }
    }
}
