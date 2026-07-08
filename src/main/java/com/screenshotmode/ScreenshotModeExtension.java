package com.screenshotmode;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import com.screenshotmode.persistence.TemplateStore;

public final class ScreenshotModeExtension implements BurpExtension {

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("Screenshot Mode");
        TemplateStore store = new TemplateStore();
        api.userInterface().registerContextMenuItemsProvider(new ScreenshotContextMenu(api, store));
        api.logging().logToOutput("Screenshot Mode loaded. Right-click a request in Repeater/Proxy/HTTP history to use it.");
    }
}
