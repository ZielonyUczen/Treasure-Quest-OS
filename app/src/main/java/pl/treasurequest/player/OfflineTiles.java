package pl.treasurequest.player;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import java.io.File;

import org.osmdroid.tileprovider.IRegisterReceiver;
import org.osmdroid.tileprovider.modules.OfflineTileProvider;
import org.osmdroid.tileprovider.tilesource.ITileSource;

/** Odczyt pakietu MBTiles przez osmdroid; offline nie korzysta z sieci. */
final class OfflineTiles {
    static final class Handle {
        private final OfflineTileProvider provider;

        Handle(OfflineTileProvider provider) {
            this.provider = provider;
        }

        OfflineTileProvider provider() { return provider; }

        void release() {
            provider.detach();
        }
    }

    static Handle create(Context host, File mbtiles, ITileSource source) throws OfflineException {
        IRegisterReceiver receiver = new IRegisterReceiver() {
            @Override
            public Intent registerReceiver(BroadcastReceiver receiver, IntentFilter filter) { return null; }

            @Override
            public void unregisterReceiver(BroadcastReceiver receiver) { }

            @Override
            public void destroy() { }
        };
        OfflineTileProvider provider;
        try {
            provider = new OfflineTileProvider(receiver, new File[]{mbtiles});
            provider.setTileSource(source);
        } catch (Exception e) {
            throw new OfflineException("Nie można odczytać archiwum kafli MBTiles", e);
        }
        return new Handle(provider);
    }
}
