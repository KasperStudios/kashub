package kasperstudios.kashub.gui.theme;

import kasperstudios.khgui.api.ITheme;

/**
 * Bridges KasHub's EditorTheme palette into KHGui's ThemeManager, so the in-game editor
 * (which renders with KHGui themes) follows the theme selected in KasHub's Settings.
 */
public final class KhGuiThemeBridge {
    private KhGuiThemeBridge() {
    }

    public static void registerAll() {
        for (EditorTheme theme : ThemeManager.getAllThemes()) {
            kasperstudios.khgui.core.ThemeManager.registerTheme(new Adapter(theme));
        }
        applyCurrent();
    }

    public static void applyCurrent() {
        apply(ThemeManager.getCurrentTheme());
    }

    public static void apply(EditorTheme theme) {
        if (theme == null) return;
        kasperstudios.khgui.core.ThemeManager.setTheme(theme.name);
    }

    private static final class Adapter implements ITheme {
        private final EditorTheme theme;

        private Adapter(EditorTheme theme) {
            this.theme = theme;
        }

        @Override public String getName() { return theme.name; }
        @Override public int getEditorBackground() { return theme.backgroundColor; }
        @Override public int getSidebarBackground() { return theme.sidebarColor; }
        @Override public int getActivityBarBackground() { return theme.sidebarColor; }
        @Override public int getTitleBarBackground() { return theme.toolbarColor; }
        @Override public int getStatusBarBackground() { return theme.statusBarColor; }
        @Override public int getTabBarBackground() { return theme.sidebarColor; }
        @Override public int getPrimaryAccent() { return theme.accentColor; }
        @Override public int getSecondaryAccent() { return theme.accentColorHover; }
        @Override public int getActiveAccent() { return theme.accentColor; }
        @Override public int getPrimaryText() { return theme.textColor; }
        @Override public int getSecondaryText() { return theme.textDimColor; }
        @Override public int getMutedText() { return theme.lineNumberColor; }
        @Override public int getInactiveText() { return theme.textDimColor; }
        @Override public int getBorder() { return theme.buttonColor; }
        @Override public int getSeparator() { return theme.buttonColor; }
        @Override public int getHover() { return theme.buttonHoverColor; }
        @Override public int getActiveBackground() { return theme.buttonColor; }
        @Override public int getSelection() { return theme.selectionColor; }
        @Override public int getSyntaxKeyword() { return theme.keywordColor; }
        @Override public int getSyntaxString() { return theme.stringColor; }
        @Override public int getSyntaxNumber() { return theme.numberColor; }
        @Override public int getSyntaxComment() { return theme.commentColor; }
        @Override public int getSyntaxVariable() { return theme.variableColor; }
        @Override public int getSyntaxFunction() { return theme.functionColor; }
        @Override public int getLineNumber() { return theme.lineNumberColor; }
        @Override public int getActiveLineNumber() { return theme.textColor; }
        @Override public int getCursor() { return theme.cursorColor; }
    }
}
