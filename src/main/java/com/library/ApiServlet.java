package com.library;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class ApiServlet extends HttpServlet {
    @FunctionalInterface
    protected interface ApiAction {
        Object run() throws Exception;
    }

    protected void execute(HttpServletRequest request, HttpServletResponse response, ApiAction action)
            throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        try {
            writeJson(response, action.run());
        } catch (ApiException exception) {
            sendError(response, exception.getStatus(), exception.getMessage());
        } catch (IllegalArgumentException exception) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
        } catch (SQLException exception) {
            if ("23000".equals(exception.getSQLState())) {
                sendError(response, HttpServletResponse.SC_CONFLICT,
                        "That roll number or email address is already registered.");
            } else {
                log("Library database request failed.", exception);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "The library service is temporarily unavailable.");
            }
        } catch (Exception exception) {
            log("Library API request failed.", exception);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "The library service is temporarily unavailable.");
        }
    }

    protected Map<String, Object> requireUser(HttpServletRequest request) throws ApiException {
        HttpSession session = request.getSession(false);
        Object user = session == null ? null : session.getAttribute("user");
        if (!(user instanceof Map<?, ?>)) throw new ApiException(401, "Please log in to continue.");
        @SuppressWarnings("unchecked")
        Map<String, Object> authenticatedUser = (Map<String, Object>) user;
        return authenticatedUser;
    }

    protected void requireCsrfToken(HttpServletRequest request) throws ApiException {
        HttpSession session = request.getSession(false);
        Object expected = session == null ? null : session.getAttribute("csrfToken");
        String actual = request.getHeader("X-CSRF-Token");
        if (!(expected instanceof String token) || actual == null
                || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(403, "Refresh the page and try again.");
        }
    }

    protected static Map<String, Object> message(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }

    private static void sendError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("success", false);
        error.put("message", message);
        writeJson(response, error);
    }

    private static void writeJson(HttpServletResponse response, Object value) throws IOException {
        response.getWriter().write(JsonUtil.stringify(value));
    }
}
