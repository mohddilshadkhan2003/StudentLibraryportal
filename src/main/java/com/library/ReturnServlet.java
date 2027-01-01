package com.library;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/return")
public class ReturnServlet extends ApiServlet {
    private final LibraryService service = new LibraryService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        execute(request, response, () -> {
            Map<String, Object> user = requireUser(request);
            requireCsrfToken(request);
            service.returnBook((Integer) user.get("id"), parseId(request.getParameter("loanId")));
            return message("Book returned. Thank you!");
        });
    }

    private static int parseId(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Select a valid loan.");
        }
    }
}
