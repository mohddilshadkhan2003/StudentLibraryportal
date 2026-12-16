package com.library;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class LoansServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.write("{\"success\":false,\"message\":\"Please log in first.\"}");
            return;
        }

        String sql = "SELECT br.id, b.title, br.due_date " +
                "FROM borrow_records br JOIN books b ON b.id = br.book_id " +
                "WHERE br.user_id = ? AND br.returned_on IS NULL ORDER BY br.due_date ASC";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, (Integer) session.getAttribute("userId"));

            try (ResultSet rs = stmt.executeQuery()) {
                out.write("[");
                boolean first = true;
                while (rs.next()) {
                    if (!first) out.write(",");
                    first = false;
                    java.sql.Date dueDate = rs.getDate("due_date");
                    out.write("{\"id\":" + rs.getInt("id") +
                            ",\"title\":\"" + JsonUtil.escape(rs.getString("title")) + "\"" +
                            ",\"dueDate\":" + (dueDate == null ? "null" : "\"" + dueDate + "\"") + "}");
                }
                out.write("]");
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"success\":false,\"message\":\"Unable to load your loans right now.\"}");
            e.printStackTrace();
        }
    }
}
