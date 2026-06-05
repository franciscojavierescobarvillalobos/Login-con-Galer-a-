package com.mycompany.loginapp;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

public class LoginApp {

    public static void main(String[] args) {

        try {
            UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
            );
        } catch (Exception e) {
            e.printStackTrace();
        }

        InMemoryStore.init();

        EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

class InMemoryStore {

    static final List<User> USERS = new ArrayList<>();

    static void init() {

        if (USERS.isEmpty()) {

            USERS.add(new User(
                    "1234",
                    Crypto.hash("1234"),
                    true
            ));
        }
    }

    static User find(String username) {

        return USERS.stream()
                .filter(u -> u.username.equals(username))
                .findFirst()
                .orElse(null);
    }

    static void save(User u) {

        User existing = find(u.username);

        if (existing == null) {

            USERS.add(u);

        } else {

            existing.passwordHash = u.passwordHash;
            existing.admin = u.admin;
        }
    }
}

class Crypto {

    static String hash(String plain) {

        try {

            MessageDigest md = MessageDigest.getInstance("SHA-256");

            byte[] digest = md.digest(
                    plain.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(digest);

        } catch (NoSuchAlgorithmException e) {

            throw new RuntimeException(e);
        }
    }
}

class User {

    final String username;
    String passwordHash;
    boolean admin;

    final List<GalleryItem> gallery = new ArrayList<>();

    User(String u, String hash, boolean admin) {

        this.username = u;
        this.passwordHash = hash;
        this.admin = admin;
    }
}

class GalleryItem {

    final File file;
    final String description;

    GalleryItem(File f, String d) {

        file = f;
        description = d;
    }
}

class LoginFrame extends JFrame {

    private final JTextField userField = new JTextField(15);
    private final JPasswordField passField = new JPasswordField(15);

    LoginFrame() {

        super("Sistema Login");

        build();
    }

    private void build() {

        JPanel p = new JPanel(new GridBagLayout());

        GridBagConstraints g = new GridBagConstraints();

        g.insets = new Insets(5, 5, 5, 5);

        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0;
        g.gridy = 0;
        p.add(new JLabel("Usuario:"), g);

        g.gridx = 1;
        p.add(userField, g);

        g.gridx = 0;
        g.gridy = 1;
        p.add(new JLabel("Contraseña:"), g);

        g.gridx = 1;
        p.add(passField, g);

        JButton login = new JButton("Ingresar");
        login.addActionListener(this::onLogin);

        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 2;

        p.add(login, g);

        JButton register = new JButton("Registrarse");
        register.addActionListener(e -> registerUser());

        g.gridy = 3;

        p.add(register, g);

        setContentPane(p);

        pack();

        setLocationRelativeTo(null);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void onLogin(ActionEvent e) {

        String u = userField.getText().trim();

        String p = new String(passField.getPassword());

        User user = InMemoryStore.find(u);

        if (user != null &&
                user.passwordHash.equals(Crypto.hash(p))) {

            dispose();

            new MainFrame(user).setVisible(true);

        } else {

            JOptionPane.showMessageDialog(
                    this,
                    "Credenciales incorrectas",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void registerUser() {

        String u = userField.getText().trim();

        String p = new String(passField.getPassword());

        if (u.isEmpty() || p.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Completa todos los campos"
            );

            return;
        }

        if (InMemoryStore.find(u) != null) {

            JOptionPane.showMessageDialog(
                    this,
                    "El usuario ya existe"
            );

            return;
        }

        InMemoryStore.save(
                new User(
                        u,
                        Crypto.hash(p),
                        false
                )
        );

        JOptionPane.showMessageDialog(
                this,
                "Usuario registrado correctamente"
        );
    }
}

class MainFrame extends JFrame {

    MainFrame(User user) {

        super("Sistema - " + user.username);

        setLayout(new BorderLayout());

        JLabel welcome = new JLabel(
                "Bienvenido: " + user.username,
                SwingConstants.CENTER
        );

        add(welcome, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        tabs.add("Galería", new GalleryPanel(user));

        if (user.admin) {

            tabs.add("Usuarios", new UserAdminPanel());
        }

        add(tabs, BorderLayout.CENTER);

        JButton logout = new JButton("Cerrar sesión");

        logout.addActionListener(e -> {

            dispose();

            new LoginFrame().setVisible(true);
        });

        add(logout, BorderLayout.SOUTH);

        setSize(900, 600);

        setLocationRelativeTo(null);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }
}

class GalleryPanel extends JPanel {

    private static final int MAX = 5;

    private final User user;

    private final JPanel thumbs =
            new JPanel(new FlowLayout(FlowLayout.LEFT));

    GalleryPanel(User u) {

        super(new BorderLayout());

        user = u;

        JButton add = new JButton("Añadir imagen");

        add.addActionListener(this::addImage);

        add(add, BorderLayout.NORTH);

        add(new JScrollPane(thumbs), BorderLayout.CENTER);

        JButton delete = new JButton("Eliminar última imagen");

        delete.addActionListener(e -> deleteImage());

        add(delete, BorderLayout.SOUTH);

        refresh();
    }

    private void refresh() {

        thumbs.removeAll();

        for (GalleryItem gi : user.gallery) {

            JPanel card = new JPanel(new BorderLayout());

            JLabel lbl = makeThumb(gi.file);

            JLabel desc = new JLabel(
                    gi.description,
                    SwingConstants.CENTER
            );

            card.add(lbl, BorderLayout.CENTER);

            card.add(desc, BorderLayout.SOUTH);

            thumbs.add(card);
        }

        revalidate();

        repaint();
    }

    private void addImage(ActionEvent e) {

        if (user.gallery.size() >= MAX) {

            JOptionPane.showMessageDialog(
                    this,
                    "Máximo de " + MAX + " imágenes"
            );

            return;
        }

        JFileChooser fc = new JFileChooser();

        if (fc.showOpenDialog(this)
                == JFileChooser.APPROVE_OPTION) {

            File img = fc.getSelectedFile();

            String name = img.getName().toLowerCase();

            if (!(name.endsWith(".png")
                    || name.endsWith(".jpg")
                    || name.endsWith(".jpeg"))) {

                JOptionPane.showMessageDialog(
                        this,
                        "Solo imágenes PNG/JPG"
                );

                return;
            }

            String desc = JOptionPane.showInputDialog(
                    this,
                    "Descripción de la imagen:"
            );

            if (desc == null) return;

            user.gallery.add(
                    new GalleryItem(img, desc)
            );

            refresh();
        }
    }

    private void deleteImage() {

        if (!user.gallery.isEmpty()) {

            user.gallery.remove(
                    user.gallery.size() - 1
            );

            refresh();
        }
    }

    private JLabel makeThumb(File imgFile) {

        ImageIcon icon =
                new ImageIcon(imgFile.getAbsolutePath());

        Image scaled = icon.getImage()
                .getScaledInstance(
                        140,
                        100,
                        Image.SCALE_SMOOTH
                );

        return new JLabel(new ImageIcon(scaled));
    }
}

class UserAdminPanel extends JPanel {

    private final JList<String> list = new JList<>();

    UserAdminPanel() {

        super(new BorderLayout());

        list.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        refreshList();

        add(new JScrollPane(list), BorderLayout.CENTER);

        JButton addBtn =
                new JButton("Nuevo / Modificar");

        addBtn.addActionListener(e -> addOrEdit());

        add(addBtn, BorderLayout.SOUTH);
    }

    private void refreshList() {

        List<String> names =
                InMemoryStore.USERS.stream()
                        .map(u -> u.username +
                                (u.admin ? " (admin)" : ""))
                        .collect(Collectors.toList());

        list.setListData(
                names.toArray(new String[0])
        );
    }

    private void addOrEdit() {

        JPanel p = new JPanel(
                new GridLayout(0, 2, 4, 4)
        );

        JTextField userField = new JTextField();

        JPasswordField passField =
                new JPasswordField();

        JCheckBox adminChk =
                new JCheckBox("Administrador");

        p.add(new JLabel("Usuario:"));
        p.add(userField);

        p.add(new JLabel("Contraseña:"));
        p.add(passField);

        p.add(new JLabel());
        p.add(adminChk);

        int op = JOptionPane.showConfirmDialog(
                this,
                p,
                "Crear / Modificar",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (op == JOptionPane.OK_OPTION) {

            String u = userField.getText().trim();

            String pw =
                    new String(passField.getPassword());

            if (u.isEmpty() || pw.isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Datos requeridos"
                );

                return;
            }

            InMemoryStore.save(
                    new User(
                            u,
                            Crypto.hash(pw),
                            adminChk.isSelected()
                    )
            );

            refreshList();
        }
    }
}
