package fr.course;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class Panneau {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var ui = new Panneau();
            Thread.ofPlatform().daemon().start(() -> {
                try (var in = new java.io.BufferedReader(new java.io.InputStreamReader(System.in,java.nio.charset.StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = in.readLine()) != null) {
                        var v = line.split("\\t",5);
                        ui.afficher(Boolean.parseBoolean(v[0]), Long.parseLong(v[1]), v[2],v[3],v[4]);
                    }
                } catch (Exception ignored) {} finally { ui.fermer(); }
            });
        });
    }
    private final JLabel temps = new JLabel("00:00"), phase = new JLabel("Prêt"),
            monde = new JLabel("Menu principal"), motif = new JLabel("—");
    private final JButton lancer = new JButton("Lancer"), arret = new JButton("Arrêter");
    private final JFrame fenetre = new JFrame("CourseLocale  ·  Survie solo");

    Panneau() {
        var fond = new JPanel(new BorderLayout(0,14));
        fond.setBackground(new Color(19,29,38));
        fond.setBorder(BorderFactory.createEmptyBorder(18,20,18,20));
        var infos = new JPanel(new GridLayout(0,1,0,5));
        infos.setOpaque(false);
        for (var l : new JLabel[]{new JLabel("COURSE LOCALE     /     26.3"),temps,phase,monde,
                new JLabel("Dernier arrêt ou échec"),motif}) {
            l.setForeground(new Color(195,215,226));
            l.setFont(new Font("Segoe UI",Font.PLAIN,14));
            infos.add(l);
        }
        phase.setForeground(new Color(93,233,186));
        phase.setFont(phase.getFont().deriveFont(Font.BOLD,20f));
        temps.setFont(new Font("Consolas", Font.BOLD,28));
        motif.setForeground(new Color(255,193,134));
        var boutons = new JPanel(new GridLayout(1,2,10,0));
        boutons.setOpaque(false);
        boutons.add(lancer); boutons.add(arret);
        lancer.addActionListener(e -> System.out.println("GO"));
        arret.addActionListener(e -> System.out.println("STOP"));
        fenetre.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { System.out.println("STOP"); fenetre.setState(Frame.ICONIFIED); }
        });
        fond.add(infos); fond.add(boutons, BorderLayout.SOUTH);
        fenetre.setContentPane(fond);
        fenetre.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        fenetre.setSize(385,360);
        fenetre.setLocation(12,60);
        fenetre.setVisible(true);
    }
    void afficher(boolean actif, long secondes, String etape, String dimension, String erreur) {
        SwingUtilities.invokeLater(() -> {
            temps.setText("%02d:%02d".formatted(secondes / 60, secondes % 60));
            phase.setText(etape);
            monde.setText(dimension);
            motif.setText(erreur);
            motif.setToolTipText(erreur);
            lancer.setEnabled(!actif);
            arret.setEnabled(actif);
        });
    }
    void fermer() { SwingUtilities.invokeLater(fenetre::dispose); }
}
