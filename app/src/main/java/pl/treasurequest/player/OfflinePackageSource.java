package pl.treasurequest.player;

import java.io.IOException;
import java.io.InputStream;

/** Źródło plików pakietu; implementacja HTTP nie jest używana w ścieżce offline po instalacji. */
interface OfflinePackageSource {
    InputStream open(String path) throws IOException;
}