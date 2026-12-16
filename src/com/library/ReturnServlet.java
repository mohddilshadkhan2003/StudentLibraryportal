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

public class ReturnServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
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

        int loanId;
        try {
            loanId = Integer.parseInt(request.getParameter("loanId"));
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"success\":false,\"message\":\"A valid loan ID is required.\"}");
            return;
        }

        int userId = (Integer) session.getAttribute("userId");
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            String findSql = "SELECT book_id FROM borrow_records WHERE id = ? AND user_id = ? AND returned_on IS NULL FOR UPDATE";
            try (PreparedStatement findStmt = conn.prepareStatement(findSql)) {
                findStmt.setInt(1, loanId);
                findStmt.setInt(2, userId);
                try (ResultSet rs = findStmt.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                        out.write("{\"success\":false,\"message\":\"Active loan not found.\"}");
                        return;
                    }

                    int bookId = rs.getInt("book_id");
                    try (PreparedStatement returnStmt = conn.prepareStatement(
                            "UPDATE borrow_records SET returned_on = NOW() WHERE id = ?")) {
                        returnStmt.setInt(1, loanId);
                        returnStmt.executeUpdate();
                    }
                    try (PreparedStatement stockStmt = conn.prepareStatement(
                            "UPDATE books SET available_copies = available_copies + 1 WHERE id = ?")) {
                        stockStmt.setInt(1, bookId);
                        stockStmt.executeUpdate();
                    }
                }
            }
            conn.commit();
            out.write("{\"success\":true,\"message\":\"Book returned successfully.\"}");
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"success\":false,\"message\":\"Unable to return this book right now.\"}");
            e.printStackTrace();
        }
    }
}
