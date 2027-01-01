package com.library;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/signup")
public class SignupServlet extends ApiServlet {
    private final LibraryService service = new LibraryService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        execute(request, response, () -> {
            service.register(request.getParameter("fullName"), request.getParameter("rollNumber"),
                    request.getParameter("email"), request.getParameter("password"));
            return message("Your account is ready. You can now log in.");
        });
    }
}
