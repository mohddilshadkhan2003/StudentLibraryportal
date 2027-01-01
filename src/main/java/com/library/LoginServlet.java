package com.library;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/login")
public class LoginServlet extends ApiServlet {
    private final LibraryService service = new LibraryService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        execute(request, response, () -> {
            Map<String, Object> user = service.authenticate(request.getParameter("rollNumber"),
                    request.getParameter("password"));
            if (user == null) throw new ApiException(401, "Roll number or password is incorrect.");
            HttpSession existing = request.getSession(false);
            if (existing != null) existing.invalidate();
            HttpSession session = request.getSession(true);
            session.setMaxInactiveInterval(30 * 60);
            session.setAttribute("user", user);
            session.setAttribute("csrfToken", CsrfUtil.createToken());
            return message("Welcome back.");
        });
    }
}
