package com.example.appbctn.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * Tiện ích xác thực: mã hóa mật khẩu SHA-256 với salt ngẫu nhiên
 */
public class AuthUtils {

    /** Tạo salt ngẫu nhiên (UUID) */
    public static String generateSalt() {
        return UUID.randomUUID().toString();
    }

    /**
     * Băm mật khẩu với salt
     * @param password mật khẩu gốc
     * @param salt     salt ngẫu nhiên
     * @return chuỗi hex SHA-256
     */
    public static String hashPassword(String password, String salt) {
        return sha256(password + salt);
    }

    /**
     * Kiểm tra mật khẩu nhập vào có đúng không
     * @param inputPassword mật khẩu người dùng nhập
     * @param storedHash    hash đã lưu trong DB
     * @param salt          salt đã lưu trong DB
     */
    public static boolean verifyPassword(String inputPassword, String storedHash, String salt) {
        if (inputPassword == null || storedHash == null || salt == null) return false;
        String inputHash = hashPassword(inputPassword, salt);
        return inputHash.equals(storedHash);
    }

    /**
     * Băm câu trả lời bảo mật (không phân biệt hoa/thường, trim khoảng trắng)
     */
    public static String hashSecurityAnswer(String answer) {
        if (answer == null) return "";
        return sha256(answer.trim().toLowerCase());
    }

    /** Kiểm tra câu trả lời bảo mật */
    public static boolean verifySecurityAnswer(String input, String storedHash) {
        if (input == null || storedHash == null) return false;
        return hashSecurityAnswer(input).equals(storedHash);
    }

    /** Validate email format */
    public static boolean isValidEmail(String email) {
        if (email == null || email.isEmpty()) return false;
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    /**
     * Validate độ mạnh mật khẩu
     * @return thông báo lỗi, hoặc null nếu hợp lệ
     */
    public static String validatePassword(String password) {
        if (password == null || password.length() < 6)
            return "Mật khẩu ít nhất 6 ký tự";
        if (!password.matches(".*[A-Za-z].*"))
            return "Mật khẩu phải chứa ít nhất 1 chữ cái";
        if (!password.matches(".*\\d.*"))
            return "Mật khẩu phải chứa ít nhất 1 chữ số";
        return null; // hợp lệ
    }

    // ======= Internal =======

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 luôn có sẵn trong Android
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
