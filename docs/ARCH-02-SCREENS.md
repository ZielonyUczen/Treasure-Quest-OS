# ARCH-02.1 — root screen ownership

Stacked on ARCH-01 (5936ced); review and validate both before integration. The existing Activity remains responsible for gameplay, GPS, audio, dialog lifetimes and navigation decisions. ScreenManager owns only the FrameLayout and launcher/game view transitions. It preserves launcher scroll during refresh, prevents duplicate launchers, includes hasPack in the cache key and ignores obsolete scroll callbacks. No changes to save, GPS permissions, team rules or Android manifest.

Acceptance: existing demo, Studio, settings and restore tests plus screen-manager test; full Android CI and screenshot review on integrated SHA. No release claim. Next slice: typed navigation decisions and lifecycle/dialog ownership, keeping GPS/QR authorization unchanged.
