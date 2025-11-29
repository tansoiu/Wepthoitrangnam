package Model;

import java.sql.*;
import java.util.*;

public class CartDAO {
    private Connection conn;
    
    public CartDAO() {
        conn = DBConnection.getConnection();
    }

    // Lấy MaGioHang của user, nếu chưa có thì tạo mới
    public int getOrCreateCartID(int maTaiKhoan) {
        int maGioHang = -1;
        String sqlCheck = "SELECT MaGioHang FROM GioHang WHERE MaTaiKhoan = ?";
        String sqlInsert = "INSERT INTO GioHang (MaTaiKhoan, NgayTao) VALUES (?, GETDATE())";
        
        try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
            psCheck.setInt(1, maTaiKhoan);
            ResultSet rs = psCheck.executeQuery();
            if (rs.next()) {
                maGioHang = rs.getInt("MaGioHang");
            } else {
                try (PreparedStatement psInsert = conn.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
                    psInsert.setInt(1, maTaiKhoan);
                    psInsert.executeUpdate();
                    ResultSet rsKey = psInsert.getGeneratedKeys();
                    if (rsKey.next()) maGioHang = rsKey.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return maGioHang;
    }

    // Lấy toàn bộ giỏ hàng từ DB
    public Map<Integer, Integer> loadCart(int maTaiKhoan) {
        Map<Integer, Integer> cart = new HashMap<>();
        String sql = """
            SELECT cth.MaSanPham, SUM(cth.SoLuong) as SoLuong
            FROM ChiTietGioHang cth
            JOIN GioHang gh ON gh.MaGioHang = cth.MaGioHang
            WHERE gh.MaTaiKhoan = ?
            GROUP BY cth.MaSanPham
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maTaiKhoan);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                cart.put(rs.getInt("MaSanPham"), rs.getInt("SoLuong"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return cart;
    }

    // Cập nhật 1 sản phẩm trong giỏ
    public void updateCart(int maTaiKhoan, int maSanPham, int soLuong) {
        int maGioHang = getOrCreateCartID(maTaiKhoan);
        if (soLuong <= 0) {
            String sql = "DELETE FROM ChiTietGioHang WHERE MaGioHang = ? AND MaSanPham = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, maGioHang);
                ps.setInt(2, maSanPham);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } else {
            String sql = """
                MERGE INTO ChiTietGioHang AS target
                USING (VALUES (?, ?, ?)) AS source (MaGioHang, MaSanPham, SoLuong)
                ON target.MaGioHang = source.MaGioHang AND target.MaSanPham = source.MaSanPham
                WHEN MATCHED THEN UPDATE SET SoLuong = source.SoLuong
                WHEN NOT MATCHED THEN INSERT (MaGioHang, MaSanPham, SoLuong) VALUES (source.MaGioHang, source.MaSanPham, source.SoLuong);
            """;
            // Nếu SQL Server không hỗ trợ MERGE → dùng cách cũ:
            String sqlUpsert = """
                IF EXISTS (SELECT 1 FROM ChiTietGioHang WHERE MaGioHang = ? AND MaSanPham = ?)
                    UPDATE ChiTietGioHang SET SoLuong = ? WHERE MaGioHang = ? AND MaSanPham = ?
                ELSE
                    INSERT INTO ChiTietGioHang (MaGioHang, MaSanPham, SoLuong) VALUES (?, ?, ?)
            """;
            try (PreparedStatement ps = conn.prepareStatement(sqlUpsert)) {
                ps.setInt(1, maGioHang);
                ps.setInt(2, maSanPham);
                ps.setInt(3, soLuong);
                ps.setInt(4, maGioHang);
                ps.setInt(5, maSanPham);
                ps.setInt(6, maGioHang);
                ps.setInt(7, maSanPham);
                ps.setInt(8, soLuong);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // XÓA 1 SẢN PHẨM
    public void removeItem(int maTaiKhoan, int maSanPham) {
        int maGioHang = getOrCreateCartID(maTaiKhoan);
        String sql = "DELETE FROM ChiTietGioHang WHERE MaGioHang = ? AND MaSanPham = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maGioHang);
            ps.setInt(2, maSanPham);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // XÓA TOÀN BỘ GIỎ HÀNG
    public void clearCart(int maTaiKhoan) {
        String sql = "DELETE FROM GioHang WHERE MaTaiKhoan = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, maTaiKhoan);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // HÀM MỚI: LƯU TOÀN BỘ GIỎ HÀNG VÀO DB (DÙNG KHI GỘP XONG)
    public void saveCart(int maTaiKhoan, Map<Integer, Integer> cart) {
        int maGioHang = getOrCreateCartID(maTaiKhoan);
        
        // Xóa giỏ cũ
        String sqlDelete = "DELETE FROM ChiTietGioHang WHERE MaGioHang = ?";
        try (PreparedStatement psDel = conn.prepareStatement(sqlDelete)) {
            psDel.setInt(1, maGioHang);
            psDel.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Thêm lại từng sản phẩm
        if (cart != null && !cart.isEmpty()) {
            String sqlInsert = "INSERT INTO ChiTietGioHang (MaGioHang, MaSanPham, SoLuong) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
                    if (e.getValue() > 0) {
                        ps.setInt(1, maGioHang);
                        ps.setInt(2, e.getKey());
                        ps.setInt(3, e.getValue());
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // GỘP GIỎ HÀNG KHÁCH + DB
    public Map<Integer, Integer> mergeCarts(Map<Integer, Integer> guestCart, Map<Integer, Integer> dbCart) {
        if (guestCart == null || guestCart.isEmpty()) return dbCart != null ? new HashMap<>(dbCart) : new HashMap<>();
        if (dbCart == null || dbCart.isEmpty()) return new HashMap<>(guestCart);

        Map<Integer, Integer> merged = new HashMap<>(dbCart);
        guestCart.forEach((id, qty) -> merged.merge(id, qty, Integer::sum));
        return merged;
    }
}