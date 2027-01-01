package com.library;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/loans")
public class LoansServlet extends ApiServlet {
    private final LibraryService service = new LibraryService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        execute(request, response, () -> {
            Map<String, Object> user = requireUser(request);
            return service.loans((Integer) user.get("id"));
        });
    }
}
