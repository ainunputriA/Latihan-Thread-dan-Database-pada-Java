import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MahasiswaDAO {
    private Connection koneksi() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL",
            "jdbc:mysql://localhost:3306/latihan_thread?connectTimeout=5000&socketTimeout=15000");
        String user = System.getenv().getOrDefault("DB_USER", "root");
        String password = System.getenv().getOrDefault("DB_PASSWORD", "");
        return DriverManager.getConnection(url, user, password);
    }

    public List<String[]> baca() throws SQLException {
        List<String[]> data = new ArrayList<>();
        String sql = "select nim, nama, kelas from mahasiswa order by nim";
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                data.add(new String[]{rs.getString("nim"), rs.getString("nama"), rs.getString("kelas")});
            }
        }
        return data;
    }

    public void tambah(String nim, String nama, String kelas) throws SQLException {
        transaksi("insert into mahasiswa (nim,nama,kelas) values (?,?,?)", nim, nama, kelas);
    }

    public void ubah(String nim, String nama, String kelas) throws SQLException {
        transaksi("update mahasiswa set nama=?, kelas=? where nim=?", nama, kelas, nim);
    }

    public void hapus(String nim) throws SQLException {
        transaksi("delete from mahasiswa where nim=?", nim);
    }

    private void transaksi(String sql, String... nilai) throws SQLException {
        try (Connection c = koneksi()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < nilai.length; i++) {
                    ps.setString(i + 1, nilai[i]);
                }
                if (ps.executeUpdate() != 1) {
                    throw new SQLException("Data tidak ditemukan. Muat ulang tabel.");
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
