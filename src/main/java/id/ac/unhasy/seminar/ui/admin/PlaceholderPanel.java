package id.ac.unhasy.seminar.ui.admin;

import id.ac.unhasy.seminar.ui.common.SurfacePanel;
import id.ac.unhasy.seminar.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class PlaceholderPanel extends JPanel {
    public PlaceholderPanel(String title) {
        setLayout(new BorderLayout(0, 22));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(30, 34, 30, 34));

        JLabel heading = new JLabel(title);
        heading.setFont(Theme.TITLE);
        heading.setForeground(Theme.NAVY);
        add(heading, BorderLayout.NORTH);

        SurfacePanel messageCard = new SurfacePanel(new BorderLayout());
        messageCard.setBorder(BorderFactory.createEmptyBorder(36, 36, 36, 36));
        JPanel centered = new JPanel(new FlowLayout(FlowLayout.CENTER));
        centered.setOpaque(false);
        JLabel message = new JLabel("Halaman " + title + " akan dikembangkan pada tahap berikutnya.");
        message.setFont(Theme.BODY);
        message.setForeground(Theme.MUTED);
        centered.add(message);
        messageCard.add(centered, BorderLayout.CENTER);
        add(messageCard, BorderLayout.CENTER);
    }
}
