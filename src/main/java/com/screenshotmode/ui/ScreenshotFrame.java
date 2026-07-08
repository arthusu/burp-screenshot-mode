package com.screenshotmode.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import com.screenshotmode.ScreenshotContextMenu;
import com.screenshotmode.model.Settings;
import com.screenshotmode.model.Template;
import com.screenshotmode.persistence.TemplateStore;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;

public final class ScreenshotFrame extends JFrame {

    private final MontoyaApi api;
    private final TemplateStore store;

    private final ContentPanel content;
    private final SettingsPanel settingsPanel;
    private Settings currentSettings;
    private String currentTemplateId;

    public ScreenshotFrame(MontoyaApi api, TemplateStore store, HttpRequestResponse rr) {
        super("Screenshot Mode");
        UiColors.refreshFromTheme();
        this.api = api;
        this.store = store;
        this.currentTemplateId = store.defaultTemplateId();
        Template tpl = store.getDefaultTemplate();
        this.currentSettings = tpl.settings().copy();

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(1400, 850);
        setLocationRelativeTo(null);

        HttpRequest req = rr.request();
        HttpResponse res = rr.hasResponse() ? rr.response() : null;
        String url = ScreenshotContextMenu.fullUrl(req);

        content = new ContentPanel(api, url, null, currentSettings);
        content.setMessages(req, res);
        if (res != null) {
            content.setFooter(res.toString().length(), 0L);
        }

        settingsPanel = new SettingsPanel(store, currentSettings, currentTemplateId, newSettings -> {
            this.currentSettings = newSettings;
            content.setSettings(newSettings);
        });
        JScrollPane settingsScroll = new JScrollPane(settingsPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        settingsScroll.setPreferredSize(new Dimension(380, 800));
        settingsScroll.setMinimumSize(new Dimension(300, 200));
        settingsScroll.getVerticalScrollBar().setUnitIncrement(16);
        settingsScroll.getHorizontalScrollBar().setUnitIncrement(16);

        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, settingsScroll, content);
        main.setDividerLocation(380);
        main.setResizeWeight(0.0);
        // Prevent the user from dragging the sidebar narrower than its minimum.
        content.setMinimumSize(new Dimension(400, 200));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        topBar.setBackground(UiColors.SURFACE_800);
        topBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.SURFACE_600));

        JButton saveBtn = new JButton("Save Screenshot");
        saveBtn.addActionListener(e -> doScreenshot(true));
        JButton clipBtn = new JButton("Copy to Clipboard");
        clipBtn.addActionListener(e -> doScreenshot(false));
        topBar.add(saveBtn);
        topBar.add(clipBtn);

        setLayout(new BorderLayout());
        add(topBar, BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);

        registerEscape();
    }

    private void registerEscape() {
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    private void doScreenshot(boolean toDisk) {
        SwingUtilities.invokeLater(() -> {
            JPanel root = content.captureRoot();
            root.validate();
            BufferedImage image = CaptureUtil.render(root, 2.0);
            if (toDisk) {
                File f = CaptureUtil.chooseSaveFile(this);
                if (f != null) {
                    try {
                        CaptureUtil.savePng(image, f);
                        api.logging().logToOutput("Screenshot saved: " + f.getAbsolutePath());
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage(),
                                "Screenshot Mode", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                CaptureUtil.copyToClipboard(image);
                api.logging().logToOutput("Screenshot copied to clipboard");
            }
        });
    }
}
