package mx.edu.uth.gps360;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

import mx.edu.uth.gps360.dto.Trayecto;
import mx.edu.uth.gps360.dto.TrayectoResponse;
import mx.edu.uth.gps360.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MenuPrincipalActivity extends AppCompatActivity {

    private boolean consultandoMapa = false;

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

        String[] elementos = new String[]{
                getString(R.string.registrar_coordenadas),
                getString(R.string.ver_trayectos),
                getString(R.string.ver_mapa),
                getString(R.string.cerrar_sesion)
        };

        ListView listaMenu = findViewById(R.id.lista_menu);
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, elementos);
        listaMenu.setAdapter(adaptador);
        listaMenu.setOnItemClickListener((adapterView, view, position, id) -> {
            if (position == 0) {
                Intent i = new Intent(this, TrayectoActivity.class);
                i.putExtra("usuario", usuario);
                startActivity(i);
            } else if (position == 1) {
                Intent i = new Intent(this, ListaTrayectoActivity.class);
                i.putExtra("usuario", usuario);
                startActivity(i);
            } else if (position == 2) {
                if (!consultandoMapa) {
                    consultandoMapa = true;
                    abrirMapaUltimoTrayecto(usuario);
                }
            } else if (position == 3) {
                finish();
            }
        });
    }

    private void abrirMapaUltimoTrayecto(String usuario) {
        Toast.makeText(this, R.string.buscando_ultimo_trayecto, Toast.LENGTH_SHORT).show();

        ApiClient.getService().consultarTrayectos(usuario).enqueue(new Callback<TrayectoResponse>() {
            @Override
            public void onResponse(Call<TrayectoResponse> call, Response<TrayectoResponse> response) {
                consultandoMapa = false;
                TrayectoResponse datos = response.body();
                if (response.isSuccessful() && datos != null && datos.getTrayectos() != null
                        && !datos.getTrayectos().isEmpty()) {
                    Trayecto ultimo = buscarUltimoTrayecto(datos.getTrayectos());
                    if (ultimo != null) {
                        Intent i = new Intent(MenuPrincipalActivity.this, MapaActivity.class);
                        i.putExtra("usuario", usuario);
                        i.putExtra("trayecto", ultimo.getNombre());
                        startActivity(i);
                        return;
                    }
                }
                Toast.makeText(MenuPrincipalActivity.this, R.string.sin_trayectos, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(Call<TrayectoResponse> call, Throwable t) {
                consultandoMapa = false;
                Toast.makeText(MenuPrincipalActivity.this, R.string.error_conexion, Toast.LENGTH_LONG).show();
            }
        });
    }

    private Trayecto buscarUltimoTrayecto(List<Trayecto> trayectos) {
        Trayecto ultimo = null;
        for (Trayecto trayecto : trayectos) {
            if (trayecto == null || trayecto.getNombre() == null
                    || trayecto.getNombre().trim().isEmpty()) {
                continue;
            }
            if (ultimo == null) {
                ultimo = trayecto;
                continue;
            }
            String fecha = trayecto.getFechaCreacion() != null ? trayecto.getFechaCreacion() : "";
            String fechaUltimo = ultimo.getFechaCreacion() != null ? ultimo.getFechaCreacion() : "";
            int comparacion = fecha.compareTo(fechaUltimo);
            if (comparacion > 0 || (comparacion == 0 && trayecto.getId() > ultimo.getId())) {
                ultimo = trayecto;
            }
        }
        return ultimo;
    }
}
