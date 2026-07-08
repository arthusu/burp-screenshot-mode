package com.screenshotmode.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * URL / SNI header bar. The URL value is a wrapping {@link JTextArea} so it
 * breaks at any character when the panel narrows (URLs have no spaces, so
 * word-wrap can't help). The whole row also stretches vertically as more
 * lines are needed.
 */
public final class UrlHeader extends JPanel {

    @Override
    public Dimension getMaximumSize() {
        Dimension pref = getPreferredSize();
        return new Dimension(Integer.MAX_VALUE, pref.height);
    }

    public UrlHeader(String url, String sni) {
        super(new BorderLayout(6, 0));
        setBackground(UiColors.SURFACE_800);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.SURFACE_600),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));
        setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel urlLabel = makeLabel("URL", UiColors.SURFACE_400);
        add(urlLabel, BorderLayout.WEST);

        JTextArea urlValue = makeValue(url == null ? "" : url, UiColors.SURFACE_100);
        add(urlValue, BorderLayout.CENTER);

        if (sni != null && !sni.isEmpty()) {
            JPanel east = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            east.setOpaque(false);
            east.add(makeLabel("SNI", UiColors.SURFACE_400));
            east.add(makeValue(sni, UiColors.AMBER_400));
            add(east, BorderLayout.EAST);
        }

        // When our width changes, the wrapping text area gets a new preferred
        // height. Walk up the parent chain and revalidate so BoxLayout uses it.
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                SwingUtilities.invokeLater(() -> {
                    Container c = UrlHeader.this;
                    while (c != null) {
                        c.invalidate();
                        c = c.getParent();
                    }
                    revalidate();
                });
            }
        });
    }

    private static JLabel makeLabel(String text, Color color) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setForeground(color);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
        return l;
    }

    private static JTextArea makeValue(String text, Color color) {
        JTextArea ta = new JTextArea(text);
        ta.setEditable(false);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(false);
        ta.setForeground(color);
        ta.setBackground(UiColors.SURFACE_700);
        ta.setCaretColor(color);
        ta.setSelectionColor(UiColors.withAlpha(color, 80));
        ta.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        ta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        // Tiny preferred width so the parent layout doesn't inflate.
        ta.setColumns(1);
        ta.setMinimumSize(new Dimension(40, 22));
        ta.setCaretPosition(0);
        return ta;
    }
}
