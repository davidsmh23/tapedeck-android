package es.davidsmh.tapedeck;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.widget.Toast;

/** Destino del menu Compartir: sin interfaz, encola la descarga M4A y se cierra. */
public class ShareActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        final String url = Api.extractUrl(in.getStringExtra(Intent.EXTRA_TEXT));
        if (url == null) {
            Toast.makeText(this, "Solo enlaces de YouTube, YouTube Music, SoundCloud o Bandcamp", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        final String cookie = CookieManager.getInstance().getCookie(Api.BASE);
        final android.content.Context app = getApplicationContext();
        Toast.makeText(app, "Enviando a Tapedeck…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int r = Api.enqueueM4a(url, cookie);
            runOnUiThread(() -> {
                if (r == Api.OK) {
                    Toast.makeText(app, "Descarga M4A en cola ✔", Toast.LENGTH_LONG).show();
                } else if (r == Api.AUTH) {
                    // sesion ausente o caducada: abrir la app para iniciar sesion; enviara la descarga despues
                    Toast.makeText(app, "Inicia sesión en Tapedeck para continuar", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(app, MainActivity.class)
                            .putExtra(MainActivity.EXTRA_PENDING_URL, url)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
                } else {
                    Toast.makeText(app, "No se pudo contactar con Tapedeck", Toast.LENGTH_LONG).show();
                }
                finish();
            });
        }).start();
    }
}
