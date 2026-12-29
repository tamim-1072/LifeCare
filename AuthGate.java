import javax.swing.*;
import java.awt.*;

public class AuthGate extends JFrame {

    private final SupabaseClient supabase;

    public AuthGate() throws Exception {

        supabase = new SupabaseClient();

        setTitle("Life Care - Authentication");
        setSize(420, 350);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridLayout(6, 1, 10, 10));

        JLabel title = new JLabel("LIFE CARE", JLabel.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 28));

        JTextField email = new JTextField();
        JPasswordField password = new JPasswordField();

        JButton login = new JButton("Login");
        JButton signup = new JButton("Sign Up");

        add(title);
        add(new JLabel("Email:"));
        add(email);
        add(new JLabel("Password:"));
        add(password);
        add(login);
        add(signup);

        login.addActionListener(e -> {
            try {
                String response = supabase.login(
                    email.getText(),
                    new String(password.getPassword())
                );

                if (supabase.getAccessToken() != null) {
                    JOptionPane.showMessageDialog(this, "Login Successful!");

                    dispose();

                    new Main().setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(this, response);
                }

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });

        signup.addActionListener(e -> {
            try {
                String response = supabase.signUp(
                    email.getText(),
                    new String(password.getPassword())
                );

                JOptionPane.showMessageDialog(this, response);

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new AuthGate().setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, e.getMessage());
            }
        });
    }
}