package mx.edu.uth.gps360;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import mx.edu.uth.gps360.adapters.TrayectoAdapter;
import mx.edu.uth.gps360.dto.Trayecto;
import mx.edu.uth.gps360.dto.TrayectoResponse;
import mx.edu.uth.gps360.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ListaTrayectoActivity extends AppCompatActivity {

    private RecyclerView rvTrayectos;
    private TrayectoAdapter adapter;
    private List<Trayecto> listaOriginal = new ArrayList<>();
    private String usuarioActual = "cjuarez"; // Usuario por defecto si no llega por Intent

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_trayecto);

        if (getIntent().hasExtra("usuario")) {
            usuarioActual = getIntent().getStringExtra("usuario");
        }

        rvTrayectos = findViewById(R.id.rvTrayectos);
        rvTrayectos.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TrayectoAdapter(listaOriginal);
        rvTrayectos.setAdapter(adapter);

        cargarTrayectos();
    }

    private void cargarTrayectos() {
        ApiClient.getService().consultarTrayectos(usuarioActual).enqueue(new Callback<TrayectoResponse>() {
            @Override
            public void onResponse(Call<TrayectoResponse> call, Response<TrayectoResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Verifica que getTrayectos() sea el getter en TrayectoResponse.java
                    List<Trayecto> datos = response.body().getTrayectos();
                    if (datos != null) {
                        listaOriginal.clear();
                        listaOriginal.addAll(datos);
                        adapter.actualizarLista(listaOriginal);
                    }
                } else {
                    Toast.makeText(ListaTrayectoActivity.this, "Error al obtener trayectos", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<TrayectoResponse> call, Throwable t) {
                Toast.makeText(ListaTrayectoActivity.this, "Fallo de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}