import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class Main {
    private final MahasiswaDAO dao = new MahasiswaDAO();
    private final JFrame frame = new JFrame("Data Mahasiswa");
    private final JTextField nim = new JTextField(), nama = new JTextField(), kelas = new JTextField();
    private final JLabel status = new JLabel("Siap");
    private final JButton simpan = new JButton("Simpan"), ubah = new JButton("Ubah"),
        hapus = new JButton("Hapus"), baru = new JButton("Baru"), muat = new JButton("Muat ulang");
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"NIM","Nama","Kelas"}, 0) {
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tabel = new JTable(model);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().tampil());
    }

    private void tampil() {
        JPanel panel = new JPanel(new BorderLayout(10, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("NIM")); form.add(nim);
        form.add(new JLabel("Nama")); form.add(nama);
        form.add(new JLabel("Kelas")); form.add(kelas);
        JPanel tombol = new JPanel();
        for (JButton b : new JButton[]{simpan, ubah, hapus, baru, muat}) tombol.add(b);
        JPanel atas = new JPanel(new BorderLayout());
        atas.add(form, BorderLayout.NORTH);
        atas.add(tombol, BorderLayout.SOUTH);
        panel.add(atas, BorderLayout.NORTH);
        panel.add(new JScrollPane(tabel), BorderLayout.CENTER);
        panel.add(status, BorderLayout.SOUTH);
        tabel.setRowHeight(26);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(250);
        tabel.getSelectionModel().addListSelectionListener(e -> {
            int i = tabel.getSelectedRow();
            if (i >= 0 && tabel.isEnabled()) {
                nim.setText((String) model.getValueAt(i,0));
                nama.setText((String) model.getValueAt(i,1));
                kelas.setText((String) model.getValueAt(i,2));
                nim.setEditable(false);
            }
        });
        baru.addActionListener(e -> kosongkan());
        simpan.addActionListener(e -> proses("Simpan"));
        ubah.addActionListener(e -> proses("Ubah"));
        hapus.addActionListener(e -> proses("Hapus"));
        muat.addActionListener(e -> proses("Baca"));
        frame.setContentPane(panel);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(680,460);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        proses("Baca");
    }

    private void kosongkan() {
        tabel.clearSelection();
        nim.setEditable(true);
        nim.setText(""); nama.setText(""); kelas.setText("");
        nim.requestFocusInWindow();
    }

    private void sibuk(boolean aktif) {
        for (Component c : new Component[]{simpan, ubah, hapus, baru, muat, tabel, nim, nama, kelas})
            c.setEnabled(!aktif);
    }

    private void proses(String aksi) {
        // Ambil input pada thread GUI sebelum memulai pekerjaan database.
        String id = nim.getText().trim(), n = nama.getText().trim(), k = kelas.getText().trim();
        boolean dipilih = tabel.getSelectedRow() >= 0;
        if (aksi.equals("Simpan") && dipilih) {
            status.setText("Klik Baru untuk menambah mahasiswa."); return;
        }
        if ((aksi.equals("Ubah") || aksi.equals("Hapus")) && !dipilih) {
            status.setText("Pilih satu baris terlebih dahulu."); return;
        }
        if ((aksi.equals("Simpan") || aksi.equals("Ubah")) && (id.isEmpty() || n.isEmpty() || k.isEmpty())) {
            status.setText("Lengkapi NIM, nama, dan kelas."); return;
        }
        if (aksi.equals("Hapus") && JOptionPane.showConfirmDialog(frame,
            "Hapus mahasiswa dengan NIM " + id + "?", "Konfirmasi", JOptionPane.YES_NO_OPTION)
            != JOptionPane.YES_OPTION) return;

        sibuk(true);
        status.setText(aksi.equals("Simpan") ? "Saving…" : "Memproses data…");
        Runnable pekerjaan = () -> {
            boolean tersimpan = false;
            try {
                switch (aksi) {
                    case "Simpan": dao.tambah(id,n,k); break;
                    case "Ubah": dao.ubah(id,n,k); break;
                    case "Hapus": dao.hapus(id); break;
                    case "Baca": break;
                    default: throw new IllegalArgumentException(aksi);
                }
                tersimpan = !aksi.equals("Baca");
                List<String[]> data = dao.baca();
                // Kembalikan pembaruan tampilan ke Event Dispatch Thread.
                SwingUtilities.invokeLater(() -> {
                    model.setRowCount(0);
                    for (String[] baris : data) model.addRow(baris);
                    sibuk(false);
                    kosongkan();
                    status.setText(aksi + " berhasil. Jumlah mahasiswa = " + data.size());
                });
            } catch (Exception ex) {
                String pesan = tersimpan ? "Perubahan tersimpan. Klik Muat ulang." : aksi + " gagal.";
                SwingUtilities.invokeLater(() -> {
                    sibuk(false);
                    status.setText(pesan);
                    JOptionPane.showMessageDialog(frame, ex.getMessage(), pesan, JOptionPane.ERROR_MESSAGE);
                });
            }
        };
        new Thread(pekerjaan, "database").start();
    }
}
