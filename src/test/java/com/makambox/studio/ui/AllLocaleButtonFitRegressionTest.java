package com.makambox.studio.ui;

import com.makambox.studio.i18n.AppLanguage;
import com.makambox.studio.i18n.LocalizationService;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import javax.swing.text.View;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Release gate that opens every MakamLab module in every supported locale.
 * Visible translated actions must fit their buttons and unresolved [keys]
 * must never reach a window.
 */
public final class AllLocaleButtonFitRegressionTest {
    private static final List<String> MODULES = List.of(
            "makam-home-single_pitch",
            "makam-home-ussak_segah_directional",
            "makam-home-hicaz_augmented_interval",
            "makam-home-glissando_analysis"
    );

    private AllLocaleButtonFitRegressionTest() { }

    public static void main(String[] arguments) throws Exception {
        System.setProperty(LocalizationService.DISABLE_PREFERENCE_WRITES_PROPERTY, "true");
        LocalizationService localization = LocalizationService.getInstance();
        AppLanguage original = localization.currentLanguage();
        Method showHome = MakamFrame.class.getDeclaredMethod("showHomeMenu");
        showHome.setAccessible(true);
        Method openWorkspace = MakamFrame.class.getDeclaredMethod("openWorkspace", MakamAnalysisMode.class,
                com.makambox.studio.theory.ReferenceSystem.class);
        openWorkspace.setAccessible(true);
        int exitCode = 0;
        try {
            SwingUtilities.invokeAndWait(() -> {
                MakamFrame frame = new MakamFrame();
                try {
                    frame.setLocation(-10_000, -10_000);
                    frame.setSize(1180, 760);
                    frame.setVisible(true);
                    for (AppLanguage language : AppLanguage.supported()) {
                        localization.setLanguage(language);
                        showHome.invoke(frame);
                        layout(frame);
                        assertWindow(frame, language.tag(), "home");
                        assertModuleBadge(frame, language.tag(), "home");
                        for (String moduleName : MODULES) {
                            AbstractButton module = (AbstractButton) findNamed(frame, moduleName);
                            if (module == null) throw new AssertionError("Missing module " + moduleName);
                            MakamAnalysisMode workspaceMode = MakamAnalysisMode.valueOf(
                                    moduleName.substring("makam-home-".length()).toUpperCase(java.util.Locale.ROOT));
                            openWorkspace.invoke(frame, workspaceMode, com.makambox.studio.theory.ReferenceSystem.AEU);
                            layout(frame);
                            assertWindow(frame, language.tag(), moduleName);
                            assertModuleBadge(frame, language.tag(), moduleName);
                            if ("makam-home-single_pitch".equals(moduleName)) {
                                JComboBox<?> mode = (JComboBox<?>) findNamed(frame,
                                        "makam-analysis-mode");
                                if (mode == null || mode.getItemCount() < 2) {
                                    throw new AssertionError("Between-pitches mode is missing");
                                }
                                mode.setSelectedIndex(1);
                                layout(frame);
                                assertWindow(frame, language.tag(),
                                        moduleName + "/between-pitches");
                            }
                            showHome.invoke(frame);
                            enterWithEkmelily(module);
                            layout(frame);
                            assertWindow(frame, language.tag(), moduleName + "/ekmelily");
                            JComboBox<?> makam = (JComboBox<?>) findNamed(frame, "makam-searchable-makam");
                            if (makam.getItemCount() != 10 || !makam.getItemAt(0).toString().equals("Bozlak")) {
                                throw new AssertionError("The Ekmelily profile list was not applied to " + moduleName);
                            }
                            showHome.invoke(frame);
                        }
                    }
                } catch (ReflectiveOperationException error) {
                    throw new RuntimeException(error);
                } finally {
                    frame.dispose();
                }
            });
        } catch (Throwable error) {
            error.printStackTrace(System.err);
            exitCode = 1;
        } finally {
            localization.setLanguage(original);
        }
        if (exitCode == 0) {
            System.out.println("ALL_LOCALE_BUTTON_FIT_OK locales="
                    + AppLanguage.supported().size() + " modules=" + MODULES.size());
        }
        System.exit(exitCode);
    }

    private static void enterWithEkmelily(AbstractButton module) {
        var selectionMade = new java.util.concurrent.atomic.AtomicBoolean();
        var select = new javax.swing.Timer(100, event -> {
            for (java.awt.Window window : java.awt.Window.getWindows()) {
                if (!window.isShowing() || !(window instanceof javax.swing.JDialog dialog)) continue;
                if (findNamed(dialog, "makam-reference-system-choice") instanceof JComboBox<?> choices) {
                    choices.setSelectedItem(com.makambox.studio.theory.ReferenceSystem.EKMELILY);
                    selectionMade.set(true);
                    ((javax.swing.Timer) event.getSource()).stop();
                    dialog.getRootPane().getDefaultButton().doClick();
                    return;
                }
            }
        });
        // The safety timer closes a broken test dialog so a layout check reports a failure.
        var timeout = new javax.swing.Timer(4000, event -> {
            for (java.awt.Window window : java.awt.Window.getWindows()) {
                if (window instanceof javax.swing.JDialog && window.isShowing()) window.dispose();
            }
        });
        timeout.setRepeats(false);
        select.start();
        timeout.start();
        try {
            module.doClick();
        } finally {
            select.stop();
            timeout.stop();
        }
        if (!selectionMade.get()) throw new AssertionError("The module did not ask for a reference system");
    }

    private static void layout(MakamFrame frame) {
        frame.validate();
        frame.getContentPane().doLayout();
        frame.validate();
    }

    private static void assertModuleBadge(MakamFrame frame, String locale, String view) {
        Container badge = (Container) findNamed(frame, "makam-active-module-badge");
        if (badge == null || badge.isShowing() == "home".equals(view)) {
            throw new AssertionError(locale + "/" + view + " wrong module badge visibility");
        }
        if (!badge.isShowing()) return;
        Rectangle brandBounds = new Rectangle(badge.getParent().getSize());
        if (badge.getWidth() < badge.getPreferredSize().width || !brandBounds.contains(badge.getBounds())) {
            throw new AssertionError(locale + "/" + view + " module badge clipped: " + badge.getBounds()
                    + " in " + brandBounds);
        }
        JLabel icon = (JLabel) badge.getComponent(0);
        JLabel label = (JLabel) badge.getComponent(badge.getComponentCount() - 1);
        String caption = label.getText();
        assertResolved(caption, locale, view);
        if (icon.getIcon() == null || icon.getWidth() < icon.getIcon().getIconWidth()
                || icon.getHeight() < icon.getIcon().getIconHeight()
                || caption == null || caption.isBlank()
                || label.getWidth() < label.getPreferredSize().width
                || !frame.getTitle().endsWith(" — " + caption)) {
            throw new AssertionError(locale + "/" + view + " module icon or title missing or clipped");
        }
        Rectangle badgeBounds = new Rectangle(badge.getSize());
        if (!badgeBounds.contains(icon.getBounds()) || !badgeBounds.contains(label.getBounds())) {
            throw new AssertionError(locale + "/" + view + " module title or icon outside badge");
        }
    }

    private static void assertWindow(Container root, String locale, String view) {
        for (Component child : root.getComponents()) {
            if (child.isShowing() && child instanceof JTextComponent text) {
                assertResolved(text.getText(), locale, view);
                if ("makam-theoretical-target".equals(text.getName())) {
                    assertTextComponentVisible(text, locale, view);
                }
            }
            if (child.isShowing() && child instanceof AbstractButton button) {
                assertResolved(button.getText(), locale, view);
            }
            if (child.isShowing() && child instanceof AutoFitButton button
                    && !(button instanceof LanguageSelectorButton<?>)) {
                paint(button);
                String text = button.getText();
                if (text != null && !text.isBlank() && !text.startsWith("<html>")
                        && text.codePointCount(0, text.length()) > 2) {
                    Insets insets = button.getInsets();
                    int required = button.getFontMetrics(button.getFont()).stringWidth(text)
                            + insets.left + insets.right + 24;
                    if (button.getIcon() != null) {
                        required += button.getIcon().getIconWidth() + button.getIconTextGap();
                    }
                    if (required > button.getWidth()) {
                        throw new AssertionError(locale + "/" + view
                                + " clipped button '" + text + "': required=" + required
                                + " actual=" + button.getWidth()
                                + " font=" + button.getFont().getSize2D());
                    }
                }
            }
            if (child instanceof Container nested) assertWindow(nested, locale, view);
        }
    }

    private static void assertTextComponentVisible(JTextComponent text, String locale,
                                                   String view) {
        Container parent = text.getParent();
        if (parent == null || text.getY() < 0
                || text.getY() + text.getHeight() > parent.getHeight()) {
            throw new AssertionError(locale + "/" + view
                    + " theory summary extends beyond its card: bounds=" + text.getBounds()
                    + " parent=" + (parent == null ? "null" : parent.getSize()));
        }
        View rootView = text.getUI().getRootView(text);
        Insets insets = text.getInsets();
        float neededHeight = rootView.getPreferredSpan(View.Y_AXIS)
                + insets.top + insets.bottom;
        if (neededHeight > text.getHeight() + 1.0f) {
            throw new AssertionError(locale + "/" + view
                    + " theory summary text is clipped: required=" + neededHeight
                    + " actual=" + text.getHeight() + " text='" + text.getText() + "'");
        }
    }

    private static void assertResolved(String text, String locale, String view) {
        if (text != null && text.matches("(?s).*\\[[A-Za-z][A-Za-z0-9_.-]+].*")) {
            throw new AssertionError(locale + "/" + view
                    + " contains unresolved localization key: " + text);
        }
    }

    private static void paint(AutoFitButton button) {
        BufferedImage image = new BufferedImage(Math.max(1, button.getWidth()),
                Math.max(1, button.getHeight()), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        button.paint(graphics);
        graphics.dispose();
    }

    private static Component findNamed(Container root, String name) {
        for (Component child : root.getComponents()) {
            if (name.equals(child.getName())) return child;
            if (child instanceof Container nested) {
                Component found = findNamed(nested, name);
                if (found != null) return found;
            }
        }
        return null;
    }
}
