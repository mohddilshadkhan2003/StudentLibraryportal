package com.library;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/api/session")
public class SessionServlet extends ApiServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        execute(request, response, () -> {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("user", requireUser(request));
            result.put("csrfToken", request.getSession(false).getAttribute("csrfToken"));
            return result;
        });
    }
}
