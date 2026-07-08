package com.screenshotmode.ui;

import com.screenshotmode.model.MatchMode;
import com.screenshotmode.model.RedactionRule;
import com.screenshotmode.model.RuleTarget;
import com.screenshotmode.util.RegexUtil;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

public final class RedactionRulePanel extends JPanel {

    public interface Handler {
        void onChanged(RedactionRule rule);
        void onDelete(RedactionRule rule);
    }

    private final RedactionRule rule;
    private final Handler handler;

    private final JTextField regexField;
    private final JComboBox<RuleTarget> targetBox;
    private final JComboBox<RedactionRule.Mode> modeBox;
    private final JButton colorBtn;
    private final JTextField replacementField;
    private final JCheckBox useGroupsBox;
    private final JList<Integer> groupsList;
    private final DefaultListModel<Integer> groupsModel;
    private final JComboBox<MatchMode> matchBox;

    public RedactionRulePanel(RedactionRule rule, Handler handler) {
        super(new GridBagLayout());
        this.rule = rule;
        this.handler = handler;
        setBackground(UiColors.SURFACE_800);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.SURFACE_600),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(2, 2, 2, 4);
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 1.0;

        regexField = new JTextField(rule.regex());
        regexField.getDocument().addDocumentListener(new SimpleDocListener(this::onRegexChanged));
        add(regexField, gc);

        JButton del = new JButton("✖");
        del.setMargin(new Insets(2, 6, 2, 6));
        del.addActionListener(e -> handler.onDelete(rule));
        gc.gridx = 1;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        add(del, gc);

        // Row 2: target / mode / color or replacement
        gc.gridy = 1;
        gc.gridx = 0;
        gc.gridwidth = 2;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;

        JPanel row = new JPanel(new GridLayout(1, 3, 6, 0));
        row.setOpaque(false);

        targetBox = new JComboBox<>(RuleTarget.values());
        targetBox.setSelectedItem(rule.target());
        targetBox.addActionListener(e -> {
            rule.setTarget((RuleTarget) targetBox.getSelectedItem());
            handler.onChanged(rule);
        });

        modeBox = new JComboBox<>(RedactionRule.Mode.values());
        modeBox.setSelectedItem(rule.mode());
        modeBox.addActionListener(e -> {
            rule.setMode((RedactionRule.Mode) modeBox.getSelectedItem());
            updateModeDependentFields();
            handler.onChanged(rule);
        });

        JPanel modeExtras = new JPanel(new BorderLayout());
        modeExtras.setOpaque(false);

        colorBtn = new JButton();
        colorBtn.setBackground(UiColors.parseHex(rule.color(), Color.BLACK));
        colorBtn.setOpaque(true);
        colorBtn.setBorder(BorderFactory.createLineBorder(UiColors.SURFACE_600));
        colorBtn.setPreferredSize(new Dimension(40, 24));
        colorBtn.addActionListener(e -> {
            Color picked = JColorChooser.showDialog(this, "Redaction Color", colorBtn.getBackground());
            if (picked != null) {
                colorBtn.setBackground(picked);
                rule.setColor(UiColors.toHex(picked));
                handler.onChanged(rule);
            }
        });

        replacementField = new JTextField(rule.replacementText());
        replacementField.getDocument().addDocumentListener(new SimpleDocListener(() -> {
            rule.setReplacementText(replacementField.getText());
            handler.onChanged(rule);
        }));

        row.add(targetBox);
        row.add(modeBox);
        row.add(modeExtras);
        add(row, gc);

        // We'll add only one of color/replacement based on mode
        this.colorBtn.putClientProperty("parent", modeExtras);
        this.replacementField.putClientProperty("parent", modeExtras);

        // Row 3: capture groups
        gc.gridy = 2;
        gc.weightx = 1.0;
        JPanel groupsRow = new JPanel(new BorderLayout(6, 0));
        groupsRow.setOpaque(false);

        groupsModel = new DefaultListModel<>();
        groupsList = new JList<>(groupsModel);
        groupsList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        useGroupsBox = new JCheckBox("Use capture groups", rule.useCaptureGroups());
        useGroupsBox.setOpaque(false);
        useGroupsBox.setForeground(UiColors.SURFACE_200);
        useGroupsBox.addActionListener(e -> {
            rule.setUseCaptureGroups(useGroupsBox.isSelected());
            if (useGroupsBox.isSelected()) {
                List<Integer> all = new ArrayList<>();
                for (int i = 0; i < groupsModel.size(); i++) all.add(groupsModel.get(i));
                rule.setSelectedGroups(all);
                groupsList.setSelectionInterval(0, Math.max(0, groupsModel.size() - 1));
            } else {
                rule.setSelectedGroups(new ArrayList<>());
                groupsList.clearSelection();
            }
            handler.onChanged(rule);
        });
        groupsList.setVisibleRowCount(2);
        groupsList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            List<Integer> sel = new ArrayList<>();
            for (int idx : groupsList.getSelectedIndices()) {
                sel.add(groupsModel.get(idx));
            }
            rule.setSelectedGroups(sel);
            handler.onChanged(rule);
        });

        JScrollPane groupsScroll = new JScrollPane(groupsList);
        groupsScroll.setPreferredSize(new Dimension(80, 40));

        groupsRow.add(useGroupsBox, BorderLayout.WEST);
        groupsRow.add(groupsScroll, BorderLayout.CENTER);
        add(groupsRow, gc);

        // Row 4: match mode
        gc.gridy = 3;
        matchBox = new JComboBox<>(MatchMode.values());
        matchBox.setSelectedItem(rule.matchMode());
        matchBox.addActionListener(e -> {
            rule.setMatchMode((MatchMode) matchBox.getSelectedItem());
            handler.onChanged(rule);
        });
        add(matchBox, gc);

        rebuildGroupOptions();
        updateModeDependentFields();
    }

    private void updateModeDependentFields() {
        JPanel parent = (JPanel) colorBtn.getClientProperty("parent");
        parent.removeAll();
        switch ((RedactionRule.Mode) modeBox.getSelectedItem()) {
            case OPAQUE -> parent.add(colorBtn, BorderLayout.CENTER);
            case REPLACE -> parent.add(replacementField, BorderLayout.CENTER);
            case BLUR -> { /* nothing */ }
        }
        parent.revalidate();
        parent.repaint();
    }

    private void onRegexChanged() {
        rule.setRegex(regexField.getText());
        rebuildGroupOptions();
        handler.onChanged(rule);
    }

    private void rebuildGroupOptions() {
        int count = RegexUtil.countCaptureGroups(rule.regex() == null ? "" : rule.regex());
        groupsModel.clear();
        for (int i = 1; i <= count; i++) groupsModel.addElement(i);
        useGroupsBox.setEnabled(count > 0);
        groupsList.setEnabled(count > 0 && useGroupsBox.isSelected());
        if (count > 0 && rule.useCaptureGroups()) {
            int[] indices = new int[rule.selectedGroups().size()];
            int j = 0;
            for (int g : rule.selectedGroups()) {
                int idx = groupsModel.indexOf(g);
                if (idx >= 0) indices[j++] = idx;
            }
            if (j > 0) {
                int[] trimmed = new int[j];
                System.arraycopy(indices, 0, trimmed, 0, j);
                groupsList.setSelectedIndices(trimmed);
            }
        }
    }
}
