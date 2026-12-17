package pl.treasurequest.player;

import android.app.Activity;
import android.view.View;
import android.widget.FrameLayout;
import java.util.Objects;

/** Owns root view switching only; never starts GPS, modifies game state, or persists progress. */
final class ScreenManager {
    private final Activity host;
    private final FrameLayout root;
    private final View game;
    private final QuestLauncher.Select select;
    private QuestLauncher launcher;
    private QuestTheme homeTheme;
    private String homeAdventure, homeTeam;
    private int homeStage;
    private boolean homeHasPack;

    ScreenManager(Activity host, View game, QuestLauncher.Select select) {
        this.host = host;
        this.game = game;
        this.select = select;
        root = new FrameLayout(host);
        root.addView(game, new FrameLayout.LayoutParams(-1, -1));
    }

    FrameLayout root() { return root; }

    void showHome(QuestTheme theme, String name, int stage, boolean hasPack, String team) {
        game.setVisibility(View.GONE);
        if (launcher != null && homeTheme == theme && homeStage == stage
                && homeHasPack == hasPack && Objects.equals(homeAdventure, name)
                && Objects.equals(homeTeam, team)) return;
        int scroll = launcher == null ? 0 : launcher.getScrollY();
        if (launcher != null) root.removeView(launcher);
        homeTheme = theme;
        homeStage = stage;
        homeHasPack = hasPack;
        homeAdventure = name;
        homeTeam = team;
        QuestLauncher current = new QuestLauncher(host, theme, name, stage, hasPack, team, select);
        launcher = current;
        root.addView(current, new FrameLayout.LayoutParams(-1, -1));
        current.post(() -> { if (launcher == current) current.scrollTo(0, scroll); });
    }

    void showGame() {
        if (launcher != null) {
            root.removeView(launcher);
            launcher = null;
        }
        game.setVisibility(View.VISIBLE);
    }
}
