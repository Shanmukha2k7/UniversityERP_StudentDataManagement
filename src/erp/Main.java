package erp;

import erp.data.DataStore;
import erp.ui.RoleSelectFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Entry point of the University ERP application. */
public class Main {
    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // fall back to default look and feel
        }
        try {
            DataStore.init();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(null, "Unable to load data files:\n" + ex.getMessage(),
                    "University ERP", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new RoleSelectFrame().setVisible(true));
    }
}
