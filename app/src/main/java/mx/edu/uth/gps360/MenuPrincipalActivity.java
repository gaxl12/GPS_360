package mx.edu.uth.gps360;

import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MenuPrincipalActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_menu_principal);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String usuario = getIntent().getStringExtra("usuario");
        if (usuario == null) {
            finish();
            return;
        }

        String nombre = getIntent().getStringExtra("nombre");
        String apellidoPaterno = getIntent().getStringExtra("apellidoPaterno");
        String correo = getIntent().getStringExtra("correo");
        int idPerfil = getIntent().getIntExtra("idPerfil", 0);

        ((TextView) findViewById(R.id.textoUsuario))
                .setText(getString(R.string.username, usuario));
        ((TextView) findViewById(R.id.textoNombre))
                .setText(getString(R.string.nombre, nombre));
        ((TextView) findViewById(R.id.textoApellido))
                .setText(getString(R.string.apellido, apellidoPaterno));
        ((TextView) findViewById(R.id.textoCorreo))
                .setText(getString(R.string.correo, correo));
        ((TextView) findViewById(R.id.textoPerfil))
                .setText(getString(R.string.perfil, String.valueOf(idPerfil)));
    }
}
