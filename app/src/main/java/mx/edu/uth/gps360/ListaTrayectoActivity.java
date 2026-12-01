package mx.edu.uth.gps360;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import mx.edu.uth.gps360.adapters.TrayectoAdapter;
import mx.edu.uth.gps360.dto.EliminarTrayectoResponse;
import mx.edu.uth.gps360.dto.RenombrarTrayectoResponse;
import mx.edu.uth.gps360.dto.Trayecto;
import mx.edu.uth.gps360.dto.TrayectoResponse;
import mx.edu.uth.gps360.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ListaTrayectoActivity extends AppCompatActivity {

    private RecyclerView rvTrayectos;
    private EditText etBuscar;
    private ImageButton btnOrdenar;
    private TrayectoAdapter adapter;
    private List<Trayecto> listaOriginal = new ArrayList<>();
    private List<Trayecto> listaFiltrada = new ArrayList<>();
    private String usuarioActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_trayecto);

        usuarioActual = getIntent().getStringExtra("usuario");
        if (usuarioActual == null || usuarioActual.trim().isEmpty()) {
            Toast.makeText(this, "No se recibió el usuario", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        rvTrayectos = findViewById(R.id.rvTrayectos);
        etBuscar = findViewById(R.id.etBuscarTrayecto);
        btnOrdenar = findViewById(R.id.btnOrdenarTrayectos);

        rvTrayectos.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TrayectoAdapter(listaFiltrada, new TrayectoAdapter.OnTrayectoActionListener() {
            @Override
            public void onSeleccionar(Trayecto trayecto) {
                if (trayecto != null && trayecto.getNombre() != null) {
                    Intent intent = new Intent(ListaTrayectoActivity.this, MapaActivity.class);
                    intent.putExtra("usuario", usuarioActual);
                    intent.putExtra("trayecto", trayecto.getNombre());
                    startActivity(intent);
                }
            }

            @Override
            public void onRenombrar(Trayecto trayecto) {
                mostrarDialogoRenombrar(trayecto);
            }

            @Override
            public void onEliminar(Trayecto trayecto) {
                mostrarDialogoEliminar(trayecto);
            }
        });
        rvTrayectos.setAdapter(adapter);

        configurarBuscador();
        configurarOrdenamiento();
        cargarTrayectos();
    }

    private void mostrarDialogoRenombrar(Trayecto trayecto) {
        EditText input = new EditText(this);
        input.setText(trayecto.getNombre());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("Renombrar trayecto")
                .setMessage("Ingresa el nuevo nombre:")
                .setView(input)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String nuevoNombre = input.getText().toString().trim();
                    if (!nuevoNombre.isEmpty() && !nuevoNombre.equals(trayecto.getNombre())) {
                        renombrarTrayectoEnServidor(trayecto, nuevoNombre);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void renombrarTrayectoEnServidor(Trayecto trayecto, String nuevoNombre) {
        ApiClient.getService().renombrarTrayecto(usuarioActual, trayecto.getNombre(), nuevoNombre)
                .enqueue(new Callback<RenombrarTrayectoResponse>() {
                    @Override
                    public void onResponse(Call<RenombrarTrayectoResponse> call, Response<RenombrarTrayectoResponse> response) {
                        RenombrarTrayectoResponse datos = response.body();
                        if (response.isSuccessful() && datos != null && datos.isRenombrado()) {
                            String mensaje = datos.getMensaje() != null
                                    ? datos.getMensaje() : "Trayecto renombrado";
                            Toast.makeText(ListaTrayectoActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                            cargarTrayectos();
                        } else {
                            String mensaje = datos != null && datos.getMensaje() != null
                                    ? datos.getMensaje() : "No se pudo renombrar";
                            Toast.makeText(ListaTrayectoActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<RenombrarTrayectoResponse> call, Throwable t) {
                        Toast.makeText(ListaTrayectoActivity.this, "Error de red: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void mostrarDialogoEliminar(Trayecto trayecto) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar trayecto")
                .setMessage("¿Seguro que deseas eliminar \"" + trayecto.getNombre() + "\"?")
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarTrayectoEnServidor(trayecto))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarTrayectoEnServidor(Trayecto trayecto) {
        ApiClient.getService().eliminarTrayecto(usuarioActual, trayecto.getNombre())
                .enqueue(new Callback<EliminarTrayectoResponse>() {
                    @Override
                    public void onResponse(Call<EliminarTrayectoResponse> call, Response<EliminarTrayectoResponse> response) {
                        EliminarTrayectoResponse datos = response.body();
                        if (response.isSuccessful() && datos != null && datos.isEliminado()) {
                            String mensaje = datos.getMensaje() != null
                                    ? datos.getMensaje() : "Trayecto eliminado";
                            Toast.makeText(ListaTrayectoActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                            cargarTrayectos();
                        } else {
                            String mensaje = datos != null && datos.getMensaje() != null
                                    ? datos.getMensaje() : "No se pudo eliminar";
                            Toast.makeText(ListaTrayectoActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<EliminarTrayectoResponse> call, Throwable t) {
                        Toast.makeText(ListaTrayectoActivity.this, "Error de red: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void configurarBuscador() {
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarLista(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filtrarLista(String texto) {
        listaFiltrada.clear();
        if (texto == null || texto.trim().isEmpty()) {
            listaFiltrada.addAll(listaOriginal);
        } else {
            String busqueda = texto.toLowerCase().trim();
            for (Trayecto t : listaOriginal) {
                if (t.getNombre() != null && t.getNombre().toLowerCase().contains(busqueda)) {
                    listaFiltrada.add(t);
                }
            }
        }
        adapter.actualizarLista(listaFiltrada);
    }

    private void configurarOrdenamiento() {
        btnOrdenar.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, btnOrdenar);
            popup.getMenu().add(0, 1, 0, "Más recientes primero");
            popup.getMenu().add(0, 2, 1, "Más antiguos primero");
            popup.getMenu().add(0, 3, 2, "Nombre (A - Z)");

            popup.setOnMenuItemClickListener(item -> {
                switch (item.getItemId()) {
                    case 1:
                        Collections.sort(listaFiltrada, (a, b) -> {
                            String f1 = a.getFechaCreacion() != null ? a.getFechaCreacion() : "";
                            String f2 = b.getFechaCreacion() != null ? b.getFechaCreacion() : "";
                            return f2.compareTo(f1);
                        });
                        break;
                    case 2:
                        Collections.sort(listaFiltrada, (a, b) -> {
                            String f1 = a.getFechaCreacion() != null ? a.getFechaCreacion() : "";
                            String f2 = b.getFechaCreacion() != null ? b.getFechaCreacion() : "";
                            return f1.compareTo(f2);
                        });
                        break;
                    case 3:
                        Collections.sort(listaFiltrada, (a, b) -> {
                            String n1 = a.getNombre() != null ? a.getNombre() : "";
                            String n2 = b.getNombre() != null ? b.getNombre() : "";
                            return n1.compareToIgnoreCase(n2);
                        });
                        break;
                }
                adapter.actualizarLista(listaFiltrada);
                return true;
            });
            popup.show();
        });
    }

    private void cargarTrayectos() {
        ApiClient.getService().consultarTrayectos(usuarioActual).enqueue(new Callback<TrayectoResponse>() {
            @Override
            public void onResponse(Call<TrayectoResponse> call, Response<TrayectoResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Trayecto> datos = response.body().getTrayectos();
                    if (datos != null) {
                        listaOriginal.clear();
                        listaOriginal.addAll(datos);
                        filtrarLista(etBuscar.getText().toString());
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