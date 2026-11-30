// 担当：山川さん（ログインのテスト）。変更する前に src/test/README.md を読み、担当外の人は担当者に相談する
package app.kintai.account;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 役割つきのログイン：管理が人を登録 → その人がメールアドレスでログイン → 役割で使える API が変わる */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH")
@AutoConfigureMockMvc
class AccountTest {
    @Autowired MockMvc mvc;

    @Test
    void 管理が社労士を登録して社労士は給与計算だけ見られる() throws Exception {
        MockHttpSession admin = login("demo", "1111");
        mvc.perform(get("/api/me").session(admin)).andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(post("/api/users").session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"Sr@Example.com\",\"name\":\"社労士 花子\",\"role\":\"SR\",\"password\":\"password123\"}"))
                .andExpect(status().isOk());
        // 同じメールは2回登録できない・短いパスワードはだめ
        mvc.perform(post("/api/users").session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"sr@example.com\",\"name\":\"x\",\"role\":\"SR\",\"password\":\"password123\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.username").exists());
        mvc.perform(post("/api/users").session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"acc@example.com\",\"name\":\"経理\",\"role\":\"ACCOUNTING\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password").exists());

        MockHttpSession sr = login("sr@example.com", "password123");
        mvc.perform(get("/api/me").session(sr)).andExpect(jsonPath("$.role").value("SR")).andExpect(jsonPath("$.name").value("社労士 花子"));
        mvc.perform(get("/api/monthly").param("ym", "2026-11").session(sr)).andExpect(status().isOk());
        mvc.perform(get("/api/employees").session(sr)).andExpect(status().isForbidden());
        mvc.perform(get("/api/users").session(sr)).andExpect(status().isForbidden());
        mvc.perform(post("/api/monthly/collect").param("ym", "2026-11").session(sr).with(csrf())).andExpect(status().isForbidden());

        // 自分のパスワードを変える
        mvc.perform(put("/api/me/password").session(sr).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current\":\"password123\",\"next\":\"newpass456\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/login").with(csrf()).param("username", "sr@example.com").param("password", "newpass456"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ACCOUNTING")
    void 経理は社員管理と設定を使えない() throws Exception {
        mvc.perform(get("/api/settings")).andExpect(status().isForbidden());
        mvc.perform(get("/api/employees")).andExpect(status().isForbidden());
    }

    private MockHttpSession login(String user, String pass) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/login").with(csrf()).param("username", user).param("password", pass))
                .andExpect(status().isOk()).andReturn().getRequest().getSession();
    }
}
