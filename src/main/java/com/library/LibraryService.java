package com.library;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class LibraryService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final LibraryDao dao;

    public LibraryService() {
        this(new LibraryDao());
    }

    public LibraryService(LibraryDao dao) {
        this.dao = dao;
    }

    public void register(String fullName, String rollNumber, String email, String password)
            throws SQLException {
        fullName = value(fullName);
        rollNumber = value(rollNumber);
        email = value(email).toLowerCase(Locale.ROOT);
        if (fullName.length() < 2 || fullName.length() > 150) {
            throw new IllegalArgumentException("Name must be between 2 and 150 characters.");
        }
        if (rollNumber.isBlank() || rollNumber.length() > 50) {
            throw new IllegalArgumentException("Enter a valid roll number (up to 50 characters).");
        }
        if (email.length() > 150 || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new IllegalArgumentException("Password must be between 8 and 128 characters.");
        }
        dao.createUser(fullName, rollNumber, email, PasswordUtil.hash(password));
    }

    public Map<String, Object> authenticate(String rollNumber, String password) throws SQLException {
        if (password == null || password.isEmpty() || password.length() > 128) return null;
        Map<String, Object> user = dao.findUserByRollNumber(value(rollNumber));
        if (user == null || !PasswordUtil.verify(password, (String) user.get("passwordHash"))) {
            return null;
        }
        user.remove("passwordHash");
        return user;
    }

    public List<Map<String, Object>> books() throws SQLException {
        return dao.listBooks();
    }

    public List<Map<String, Object>> loans(int userId) throws SQLException {
        return dao.listActiveLoans(userId);
    }

    public void borrow(int userId, int bookId) throws SQLException, ApiException {
        if (bookId <= 0) throw new IllegalArgumentException("Select a valid title.");
        dao.borrowBook(userId, bookId);
    }

    public void returnBook(int userId, int loanId) throws SQLException, ApiException {
        if (loanId <= 0) throw new IllegalArgumentException("Select a valid loan.");
        dao.returnBook(userId, loanId);
    }

    private static String value(String text) {
        return text == null ? "" : text.trim();
    }
}
