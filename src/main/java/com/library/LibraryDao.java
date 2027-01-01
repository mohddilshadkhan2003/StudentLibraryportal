package com.library;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LibraryDao {
    public void createUser(String fullName, String rollNumber, String email, String passwordHash)
            throws SQLException {
        String sql = "INSERT INTO users (full_name, roll_number, email, password_hash) VALUES (?, ?, ?, ?)";
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, fullName);
            statement.setString(2, rollNumber);
            statement.setString(3, email);
            statement.setString(4, passwordHash);
            statement.executeUpdate();
        }
    }

    public Map<String, Object> findUserByRollNumber(String rollNumber) throws SQLException {
        String sql = "SELECT id, full_name, roll_number, email, password_hash FROM users WHERE roll_number = ?";
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, rollNumber);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                Map<String, Object> user = new LinkedHashMap<>();
                user.put("id", result.getInt("id"));
                user.put("fullName", result.getString("full_name"));
                user.put("rollNumber", result.getString("roll_number"));
                user.put("email", result.getString("email"));
                user.put("passwordHash", result.getString("password_hash"));
                return user;
            }
        }
    }

    public List<Map<String, Object>> listBooks() throws SQLException {
        String sql = "SELECT id, title, author, category, available_copies "
                + "FROM books WHERE is_active = 1 ORDER BY title";
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Map<String, Object>> books = new ArrayList<>();
            while (result.next()) {
                Map<String, Object> book = new LinkedHashMap<>();
                book.put("id", result.getInt("id"));
                book.put("title", result.getString("title"));
                book.put("author", result.getString("author"));
                book.put("category", result.getString("category"));
                book.put("availableCopies", result.getInt("available_copies"));
                books.add(book);
            }
            return books;
        }
    }

    public List<Map<String, Object>> listActiveLoans(int userId) throws SQLException {
        String sql = "SELECT br.id, b.title, br.due_date FROM borrow_records br "
                + "JOIN books b ON b.id = br.book_id "
                + "WHERE br.user_id = ? AND br.returned_on IS NULL ORDER BY br.due_date";
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                List<Map<String, Object>> loans = new ArrayList<>();
                while (result.next()) {
                    Map<String, Object> loan = new LinkedHashMap<>();
                    loan.put("id", result.getInt("id"));
                    loan.put("title", result.getString("title"));
                    Date dueDate = result.getDate("due_date");
                    loan.put("dueDate", dueDate == null ? null : dueDate.toString());
                    loans.add(loan);
                }
                return loans;
            }
        }
    }

    public void borrowBook(int userId, int bookId) throws SQLException, ApiException {
        String countSql = "SELECT COUNT(*) FROM borrow_records WHERE user_id = ? AND returned_on IS NULL";
        String stockSql = "UPDATE books SET available_copies = available_copies - 1 "
                + "WHERE id = ? AND is_active = 1 AND available_copies > 0";
        String insertSql = "INSERT INTO borrow_records (user_id, book_id, borrowed_at, due_date) "
                + "VALUES (?, ?, CURRENT_DATE, DATE_ADD(CURRENT_DATE, INTERVAL 14 DAY))";
        try (Connection connection = DBUtil.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lockUser = connection.prepareStatement(
                        "SELECT id FROM users WHERE id = ? FOR UPDATE")) {
                    lockUser.setInt(1, userId);
                    try (ResultSet result = lockUser.executeQuery()) {
                        if (!result.next()) throw new ApiException(401, "Please log in again.");
                    }
                }
                try (PreparedStatement count = connection.prepareStatement(countSql)) {
                    count.setInt(1, userId);
                    try (ResultSet result = count.executeQuery()) {
                        result.next();
                        if (result.getInt(1) >= 5) {
                            throw new ApiException(409, "You can have up to five active loans at a time.");
                        }
                    }
                }
                try (PreparedStatement stock = connection.prepareStatement(stockSql)) {
                    stock.setInt(1, bookId);
                    if (stock.executeUpdate() == 0) {
                        throw new ApiException(409, "This title is unavailable. Refresh the catalog and try again.");
                    }
                }
                try (PreparedStatement insert = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    insert.setInt(1, userId);
                    insert.setInt(2, bookId);
                    insert.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | ApiException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }

    public void returnBook(int userId, int loanId) throws SQLException, ApiException {
        try (Connection connection = DBUtil.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int bookId;
                String findSql = "SELECT book_id FROM borrow_records "
                        + "WHERE id = ? AND user_id = ? AND returned_on IS NULL FOR UPDATE";
                try (PreparedStatement find = connection.prepareStatement(findSql)) {
                    find.setInt(1, loanId);
                    find.setInt(2, userId);
                    try (ResultSet result = find.executeQuery()) {
                        if (!result.next()) throw new ApiException(404, "That active loan could not be found.");
                        bookId = result.getInt("book_id");
                    }
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE borrow_records SET returned_on = CURRENT_DATE WHERE id = ?")) {
                    update.setInt(1, loanId);
                    update.executeUpdate();
                }
                try (PreparedStatement stock = connection.prepareStatement(
                        "UPDATE books SET available_copies = available_copies + 1 WHERE id = ?")) {
                    stock.setInt(1, bookId);
                    stock.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | ApiException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }
}
