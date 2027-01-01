package com.library;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/api/logout")
public class LogoutServlet extends ApiServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        execute(request, response, () -> {
            requireUser(request);
            requireCsrfToken(request);
            HttpSession session = request.getSession(false);
            if (session != null) session.invalidate();
            return message("You have been logged out.");
        });
    }
}
