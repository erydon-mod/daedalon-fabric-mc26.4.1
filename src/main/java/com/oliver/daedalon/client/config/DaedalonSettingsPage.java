package com.oliver.daedalon.client.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import java.util.ArrayList;
import java.util.List;

/** Shared chrome and a clipped, scrollable body; footer actions never scroll away. */
abstract class DaedalonSettingsPage extends Screen {
    protected final Screen parent;
    protected DaedalonConfigLayout.Frame panel;
    private final List<Paragraph> paragraphs = new ArrayList<>();
    private final List<Control> controls = new ArrayList<>();
    private int cursor;
    private int scroll;
    private DaedalonConfigLayout.ScrollBar scrollBar;
    private boolean draggingScroll;
    private boolean logoAvailable;

    DaedalonSettingsPage(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    @Override protected final void init() {
        panel = DaedalonConfigLayout.frame(width, height);
        logoAvailable = PortoriumLogo.available(minecraft.getResourceManager());
        paragraphs.clear();
        controls.clear();
        cursor = 0;
        draggingScroll = false;
        buildContent();
        for (Control control : controls) control.enabled = control.button.active;
        buildFooter();
        setScroll(scroll);
    }

    protected abstract void buildContent();

    protected void buildFooter() {
        footerButton(panel.contentLeft(), panel.contentWidth(), Component.translatable("gui.back"), button -> onClose(),
                DaedalonConfigUi.Button.Style.QUIET);
    }

    protected final void paragraph(Component text) { paragraph(text, DaedalonConfigUi.MUTED_TEXT_COLOR); }

    protected final void paragraph(Component text, int color) {
        List<FormattedCharSequence> lines = font.split(text, panel.contentWidth());
        paragraphs.add(new Paragraph(text, lines, cursor, color));
        cursor += lines.size() * DaedalonConfigUi.lineHeight(font) + 8;
    }

    protected final DaedalonConfigUi.Button button(Component text, net.minecraft.client.gui.components.Button.OnPress action) {
        var button = contentButton(panel.contentLeft(), panel.contentWidth(), text, action);
        cursor += DaedalonConfigLayout.BUTTON_HEIGHT + DaedalonConfigLayout.ROW_GAP;
        return button;
    }

    protected final void buttonPair(Component first, Component firstHelp, net.minecraft.client.gui.components.Button.OnPress firstAction,
                                    Component second, Component secondHelp, net.minecraft.client.gui.components.Button.OnPress secondAction) {
        int half = (panel.contentWidth() - 8) / 2;
        contentButton(panel.contentLeft(), half, first, firstAction).help(firstHelp);
        contentButton(panel.contentLeft() + half + 8, half, second, secondAction).help(secondHelp);
        cursor += DaedalonConfigLayout.BUTTON_HEIGHT + DaedalonConfigLayout.ROW_GAP;
    }

    private DaedalonConfigUi.Button contentButton(int x, int buttonWidth, Component text,
                                                  net.minecraft.client.gui.components.Button.OnPress action) {
        var button = addRenderableWidget(new DaedalonConfigUi.Button(x, panel.contentTop() + cursor, buttonWidth,
                text, action, DaedalonConfigUi.Button.Style.NEUTRAL));
        controls.add(new Control(button, cursor));
        return button;
    }

    protected final DaedalonConfigUi.Button footerButton(int x, int buttonWidth, Component text,
                                                         net.minecraft.client.gui.components.Button.OnPress action,
                                                         DaedalonConfigUi.Button.Style style) {
        return addRenderableWidget(new DaedalonConfigUi.Button(x, panel.footerTop(), buttonWidth, text, action, style));
    }

    protected final void rebuildPage() {
        scroll = 0;
        setFocused(null);
        rebuildWidgets();
    }

    private int maxScroll() { return DaedalonConfigLayout.maxScroll(cursor, panel.contentHeight()); }

    private void setScroll(int value) {
        scroll = DaedalonConfigLayout.clampScroll(value, cursor, panel.contentHeight());
        // Geometry depends only on layout and scroll state, so drawing and pointer input share one snapshot.
        scrollBar = DaedalonConfigLayout.scrollBar(panel, scroll, maxScroll());
        for (Control control : controls) {
            boolean visible = DaedalonConfigLayout.controlVisible(control.top, control.button.getHeight(),
                    scroll, panel.contentHeight());
            control.button.setY(panel.contentTop() + control.top - scroll);
            control.button.setVisible(visible);
            control.button.active = visible && control.enabled;
            if (!visible && getFocused() == control.button) setFocused(null);
        }
    }

    // Screen.render now paints its background before the widgets. drawPage has already drawn ours.
    @Override public void extractBackground(GuiGraphicsExtractor context) { }

    @Override public void extractRenderState(GuiGraphicsExtractor context) {
        DaedalonConfigUi.drawPage(context, width, height, panel, title, logoAvailable);
        context.enableScissor(panel.contentLeft(), panel.contentTop(),
                panel.contentLeft() + panel.contentWidth(), panel.contentBottom());
        int lineHeight = DaedalonConfigUi.lineHeight(font);
        for (Paragraph paragraph : paragraphs) {
            int y = panel.contentTop() + paragraph.top() - scroll;
            for (FormattedCharSequence line : paragraph.lines()) {
                if (y + lineHeight >= panel.contentTop() && y < panel.contentBottom())
                    context.text(font, line, panel.contentLeft(), y, paragraph.color(), false);
                y += lineHeight;
            }
        }
        context.disableScissor();
        DaedalonConfigUi.drawScrollBar(context, scrollBar, context.mouseX(), context.mouseY());
        super.extractRenderState(context);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontalAmount, double amount) {
        if (x >= panel.left() && x < panel.right() && y >= panel.contentTop() && y < panel.contentBottom()) {
            setScroll(scroll - (int) Math.round(amount * DaedalonConfigUi.lineHeight(font) * 3));
            return true;
        }
        return super.mouseScrolled(x, y, horizontalAmount, amount);
    }

    private boolean overScrollBar(double x, double y) {
        return scrollBar.maxScroll() > 0 && scrollBar.contains(x, y);
    }

    private void scrollToPointer(double y) {
        setScroll(scrollBar.valueAt(y));
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.isLeftMouse() && overScrollBar(event.x(), event.y())) {
            draggingScroll = true;
            scrollToPointer(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.isLeftMouse() && draggingScroll) {
            scrollToPointer(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (event.isLeftMouse() && draggingScroll) {
            draggingScroll = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override public boolean keyPressed(KeyEvent input) {
        int target;
        switch (input.key()) {
            case InputConstants.KEY_PAGEUP -> target = scroll - DaedalonConfigLayout.pageStep(panel.contentHeight());
            case InputConstants.KEY_PAGEDOWN -> target = scroll + DaedalonConfigLayout.pageStep(panel.contentHeight());
            case InputConstants.KEY_HOME -> target = 0;
            case InputConstants.KEY_END -> target = maxScroll();
            default -> { return super.keyPressed(input); }
        }
        setScroll(target);
        return true;
    }

    @Override public Component getNarrationMessage() {
        var narration = title.copy();
        for (Paragraph paragraph : paragraphs) narration.append(". ").append(paragraph.text());
        return narration;
    }

    @Override public void onClose() { if (minecraft != null) minecraft.gui.setScreen(parent); }

    private record Paragraph(Component text, List<FormattedCharSequence> lines, int top, int color) { }
    private static final class Control {
        private final DaedalonConfigUi.Button button;
        private final int top;
        private boolean enabled;
        private Control(DaedalonConfigUi.Button button, int top) { this.button = button; this.top = top; }
    }
}
