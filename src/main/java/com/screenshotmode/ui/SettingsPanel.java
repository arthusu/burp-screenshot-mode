package com.screenshotmode.ui;

import com.screenshotmode.model.Disposition;
import com.screenshotmode.model.HeaderHideTarget;
import com.screenshotmode.model.RedactionRule;
import com.screenshotmode.model.Settings;
import com.screenshotmode.model.Template;
import com.screenshotmode.model.WidthSetting;
import com.screenshotmode.persistence.TemplateStore;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.Scrollable;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class SettingsPanel extends JPanel implements Scrollable {

    private final TemplateStore store;
    private Settings settings;
    private String selectedTemplateId;
    private final Consumer<Settings> onChange;

    private final JComboBox<Template> templateBox;
    private final JComboBox<HeaderHideTarget> headerTargetBox;
    private final JTextArea headersArea;
    private final JComboBox<Disposition> dispositionBox;
    private final JComboBox<WidthSetting.Mode> widthBox;
    private final JSpinner widthPixelSpinner;
    private final JPanel widthExtras;
    private final JPanel redactionsList;

    private boolean suppressEvents = false;

    public SettingsPanel(TemplateStore store, Settings initialSettings, String selectedTemplateId,
                         Consumer<Settings> onChange) {
        super();
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(UiColors.SURFACE_800);
        this.store = store;
        this.settings = initialSettings;
        this.selectedTemplateId = selectedTemplateId;
        this.onChange = onChange;

        // ---- Template section ----
        add(sectionLabel("Template"));
        JPanel tplRow = new JPanel(new BorderLayout(6, 0));
        tplRow.setOpaque(false);
        templateBox = new JComboBox<>();
        refreshTemplateBox();
        templateBox.addActionListener(e -> {
            if (suppressEvents) return;
            Template t = (Template) templateBox.getSelectedItem();
            if (t == null) return;
            this.selectedTemplateId = t.id();
            this.settings = t.settings().copy();
            rebuildUi();
            onChange.accept(settings);
        });

        JPanel tplButtons = new JPanel(new WrapLayout(FlowLayout.LEFT, 4, 4));
        tplButtons.setOpaque(false);
        JButton reset = compactBtn("Reset", "Reset to template defaults");
        reset.addActionListener(e -> {
            Template t = store.getTemplateById(selectedTemplateId);
            if (t != null) {
                this.settings = t.settings().copy();
                rebuildUi();
                onChange.accept(settings);
            }
        });
        JButton update = compactBtn("Update", "Update current template with current settings");
        update.addActionListener(e -> {
            if (selectedTemplateId != null) {
                store.updateTemplate(selectedTemplateId, settings);
                refreshTemplateBox();
            }
        });
        JButton saveAs = compactBtn("Save as…", "Save settings as a new template");
        saveAs.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Template name:", "New Template",
                    JOptionPane.PLAIN_MESSAGE);
            if (name != null && !name.trim().isEmpty()) {
                Template t = store.createTemplate(name.trim(), settings);
                this.selectedTemplateId = t.id();
                refreshTemplateBox();
                templateBox.setSelectedItem(t);
            }
        });
        JButton setDefault = compactBtn("Set Default", "Use this template by default in all projects");
        setDefault.addActionListener(e -> {
            Template current = (Template) templateBox.getSelectedItem();
            if (current == null) return;
            String idToSet = current.id();
            boolean ok = store.setDefaultTemplate(idToSet);
            if (ok) {
                this.selectedTemplateId = idToSet;
                refreshTemplateBox();
                JOptionPane.showMessageDialog(this,
                        "\"" + current.name() + "\" is now the default template.",
                        "Screenshot Mode", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        JButton delete = compactBtn("Delete", "Delete the selected template");
        delete.addActionListener(e -> {
            if (selectedTemplateId == null) return;
            if (selectedTemplateId.equals(store.defaultTemplateId())) {
                JOptionPane.showMessageDialog(this,
                        "Cannot delete the default template. Set another template as default first.",
                        "Screenshot Mode", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Delete this template?", "Screenshot Mode", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                store.deleteTemplate(selectedTemplateId);
                Template def = store.getDefaultTemplate();
                this.selectedTemplateId = def.id();
                this.settings = def.settings().copy();
                refreshTemplateBox();
                rebuildUi();
                onChange.accept(settings);
            }
        });
        tplButtons.add(reset);
        tplButtons.add(update);
        tplButtons.add(saveAs);
        tplButtons.add(setDefault);
        tplButtons.add(delete);

        tplRow.add(templateBox, BorderLayout.CENTER);
        tplRow.add(tplButtons, BorderLayout.SOUTH);
        tplRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(tplRow);
        add(Box.createVerticalStrut(12));

        // ---- Hidden Headers ----
        add(sectionLabel("Headers to Hide"));
        add(small("One header per line. Prefix with ! to always show"));
        headerTargetBox = new JComboBox<>(HeaderHideTarget.values());
        headerTargetBox.addActionListener(e -> {
            if (suppressEvents) return;
            refreshHeadersArea();
        });
        capHeight(headerTargetBox);
        add(headerTargetBox);
        headersArea = new JTextArea(4, 24);
        headersArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        headersArea.getDocument().addDocumentListener(new SimpleDocListener(() -> {
            if (suppressEvents) return;
            HeaderHideTarget tgt = (HeaderHideTarget) headerTargetBox.getSelectedItem();
            List<String> lines = new ArrayList<>();
            for (String s : headersArea.getText().split("\n")) {
                String t = s.trim();
                if (!t.isEmpty()) lines.add(t);
            }
            settings.headersToHide().setForTarget(tgt, lines);
            onChange.accept(settings);
        }));
        JScrollPane headersScroll = new JScrollPane(headersArea);
        capHeight(headersScroll);
        add(headersScroll);
        add(Box.createVerticalStrut(12));

        // ---- Layout ----
        add(sectionLabel("Layout"));
        dispositionBox = new JComboBox<>(Disposition.values());
        dispositionBox.addActionListener(e -> {
            if (suppressEvents) return;
            settings.setDisposition((Disposition) dispositionBox.getSelectedItem());
            onChange.accept(settings);
        });
        capHeight(dispositionBox);
        add(dispositionBox);
        add(Box.createVerticalStrut(12));

        // ---- Width ----
        add(sectionLabel("Content Width"));
        JPanel widthRow = new JPanel(new BorderLayout(6, 0));
        widthRow.setOpaque(false);
        widthBox = new JComboBox<>(WidthSetting.Mode.values());
        widthBox.addActionListener(e -> {
            if (suppressEvents) return;
            WidthSetting.Mode m = (WidthSetting.Mode) widthBox.getSelectedItem();
            settings.setWidth(switch (m) {
                case FULL -> new WidthSetting.Full();
                case PIXEL -> new WidthSetting.Pixel(800);
                case A4 -> new WidthSetting.A4();
                case LETTER -> new WidthSetting.Letter();
            });
            updateWidthExtras();
            onChange.accept(settings);
        });
        widthPixelSpinner = new JSpinner(new SpinnerNumberModel(800, 200, 4000, 50));
        widthPixelSpinner.addChangeListener(e -> {
            if (suppressEvents) return;
            if (settings.width().mode() == WidthSetting.Mode.PIXEL) {
                int val = ((Number) widthPixelSpinner.getValue()).intValue();
                settings.setWidth(new WidthSetting.Pixel(val));
                onChange.accept(settings);
            }
        });
        widthExtras = new JPanel(new BorderLayout());
        widthExtras.setOpaque(false);
        widthRow.add(widthBox, BorderLayout.WEST);
        widthRow.add(widthExtras, BorderLayout.CENTER);
        capHeight(widthRow);
        add(widthRow);
        add(Box.createVerticalStrut(12));

        // ---- Redactions ----
        JPanel rdHeader = new JPanel(new BorderLayout());
        rdHeader.setOpaque(false);
        rdHeader.add(sectionLabel("Redactions"), BorderLayout.WEST);
        JButton addRd = compactBtn("+ Add", "Add a new redaction rule");
        addRd.addActionListener(e -> {
            RedactionRule r = new RedactionRule();
            settings.redactions().add(r);
            rebuildRedactions();
            onChange.accept(settings);
        });
        rdHeader.add(addRd, BorderLayout.EAST);
        add(rdHeader);
        redactionsList = new JPanel();
        redactionsList.setLayout(new BoxLayout(redactionsList, BoxLayout.Y_AXIS));
        redactionsList.setOpaque(false);
        add(redactionsList);

        rebuildUi();
    }

    public void setSelectedTemplateId(String id) {
        this.selectedTemplateId = id;
        Template t = store.getTemplateById(id);
        if (t != null) {
            suppressEvents = true;
            templateBox.setSelectedItem(t);
            suppressEvents = false;
        }
    }

    public Settings settings() {
        return settings;
    }

    public String selectedTemplateId() {
        return selectedTemplateId;
    }

    private JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(UiColors.SURFACE_200);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JButton compactBtn(String text, String tooltip) {
        JButton b = new JButton(text);
        b.setToolTipText(tooltip);
        b.setMargin(new Insets(2, 8, 2, 8));
        return b;
    }

    private JLabel small(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(UiColors.SURFACE_400);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 10f));
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static void capHeight(JComponent c) {
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
    }

    private void refreshTemplateBox() {
        suppressEvents = true;
        DefaultComboBoxModel<Template> model = new DefaultComboBoxModel<>();
        Template selected = null;
        String defId = store.defaultTemplateId();
        for (Template t : store.templates()) {
            model.addElement(t);
            if (t.id().equals(selectedTemplateId)) selected = t;
        }
        templateBox.setModel(model);
        templateBox.setRenderer(new DefaultTemplateRenderer(defId));
        if (selected != null) templateBox.setSelectedItem(selected);
        suppressEvents = false;
    }

    private void rebuildUi() {
        suppressEvents = true;
        refreshHeadersArea();
        dispositionBox.setSelectedItem(settings.disposition());
        widthBox.setSelectedItem(settings.width().mode());
        if (settings.width() instanceof WidthSetting.Pixel p) {
            widthPixelSpinner.setValue(p.value());
        }
        updateWidthExtras();
        rebuildRedactions();
        suppressEvents = false;
    }

    private void refreshHeadersArea() {
        suppressEvents = true;
        HeaderHideTarget tgt = (HeaderHideTarget) headerTargetBox.getSelectedItem();
        if (tgt == null) tgt = HeaderHideTarget.BOTH;
        List<String> list = settings.headersToHide().forTarget(tgt);
        headersArea.setText(String.join("\n", list));
        headersArea.setCaretPosition(0);
        suppressEvents = false;
    }

    private void updateWidthExtras() {
        widthExtras.removeAll();
        if (settings.width().mode() == WidthSetting.Mode.PIXEL) {
            widthExtras.add(widthPixelSpinner, BorderLayout.CENTER);
        }
        widthExtras.revalidate();
        widthExtras.repaint();
    }

    private void rebuildRedactions() {
        redactionsList.removeAll();
        for (RedactionRule rule : settings.redactions()) {
            RedactionRulePanel panel = new RedactionRulePanel(rule, new RedactionRulePanel.Handler() {
                @Override
                public void onChanged(RedactionRule r) {
                    onChange.accept(settings);
                }
                @Override
                public void onDelete(RedactionRule r) {
                    settings.redactions().remove(r);
                    rebuildRedactions();
                    onChange.accept(settings);
                }
            });
            panel.setAlignmentX(Component.LEFT_ALIGNMENT);
            redactionsList.add(panel);
            redactionsList.add(Box.createVerticalStrut(6));
        }
        redactionsList.revalidate();
        redactionsList.repaint();
    }

    public void notifyRedactionAdded() {
        rebuildRedactions();
    }

    public void notifyHeadersChanged() {
        refreshHeadersArea();
    }

    // -- Scrollable: force panel width to viewport, scroll only vertically --

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 64;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    private static final class DefaultTemplateRenderer extends javax.swing.DefaultListCellRenderer {
        private final String defaultId;

        DefaultTemplateRenderer(String defaultId) {
            this.defaultId = defaultId;
        }

        @Override
        public java.awt.Component getListCellRendererComponent(
                javax.swing.JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Template t && t.id().equals(defaultId)) {
                setText(t.name() + "  [default]");
            }
            return this;
        }
    }
}
