package com.soundemotion;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpSession;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class MockClient {

    private final MockMvc mvc;
    private MockHttpSession session;
    private Cookie xsrfCookie;
    private String xsrfToken;

    private MockClient(MockMvc mvc) {
        this.mvc = mvc;
    }

    static MockClient open(MockMvc mvc) throws Exception {
        MockClient client = new MockClient(mvc);
        client.send(get("/api/v1/auth/me"));
        return client;
    }

    ResultActions send(MockHttpServletRequestBuilder builder) throws Exception {
        if (session != null) {
            builder.session(session);
        }
        if (xsrfCookie != null) {
            builder.cookie(xsrfCookie);
        }
        String method = builder.buildRequest(new MockServletContext()).getMethod();
        if (!"GET".equals(method) && !"HEAD".equals(method)) {
            if (xsrfToken == null) {
                send(get("/api/v1/auth/me"));
            }
            builder.header("X-XSRF-TOKEN", xsrfToken);
        }

        ResultActions actions = mvc.perform(builder);
        MvcResult result = actions.andReturn();
        HttpSession currentSession = result.getRequest().getSession(false);
        if (currentSession instanceof MockHttpSession mockSession) {
            this.session = mockSession.isInvalid() ? null : mockSession;
        } else {
            this.session = null;
        }

        Cookie newXsrf = result.getResponse().getCookie("XSRF-TOKEN");
        if (newXsrf != null && newXsrf.getValue() != null && !newXsrf.getValue().isEmpty()) {
            this.xsrfCookie = newXsrf;
            this.xsrfToken = URLDecoder.decode(newXsrf.getValue(), StandardCharsets.UTF_8);
        }
        return actions;
    }

    MockHttpSession session() {
        return session;
    }
}
