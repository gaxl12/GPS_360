package mx.edu.uth.gps360;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.Priority;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;

import java.util.Locale;

import mx.edu.uth.gps360.dto.CoordenadaResponse;
import mx.edu.uth.gps360.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TrayectoActivity extends AppCompatActivity {

    private static final long INTERVALO_MS=1000;
    private EditText etTrayecto;
    private Button btnCaptura;

    private TextView tvEstado;
    private TextView tvUltimaCoordenada;
    private FusedLocationProviderClient clienteUbicacion;
    private LocationRequest locationRequest;
    private LocationCallback locationCallBack;
    private boolean capturando= false;
    private int puntosEnviados=0;
    private String usuario;
    private String trayecto;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_trayecto);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etTrayecto = findViewById(R.id.etTrayecto);
        btnCaptura = findViewById(R.id.btnCaptura);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);

        usuario = getIntent().getStringExtra("usuario");
        if(usuario == null){
            usuario = "invitado";
        }

        clienteUbicacion = LocationServices.getFusedLocationProviderClient(this);

        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,INTERVALO_MS).setMinUpdateIntervalMillis(INTERVALO_MS/2).build();

        locationCallBack = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                Location ubicacion = locationResult.getLastLocation();
                if(ubicacion!=null){
                    enviarCoordenada(
                            ubicacion.getLatitude(),
                            ubicacion.getLongitude()
                    );
                }
            }
        };

        btnCaptura.setOnClickListener(v ->{
            if(capturando){
                detenerCaptura();
            }else{
                validarYComenzar();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true){
            @Override
            public void handleOnBackPressed() {
                if(capturando){
                    Toast.makeText(TrayectoActivity.this, "Deten la captura antes de salir", Toast.LENGTH_SHORT).show();
                }else{
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }
    private final ActivityResultLauncher<String[]> permisosLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado ->{
                        Boolean finaccess = resultado.get(
                                Manifest.permission.ACCESS_FINE_LOCATION);
                        if (Boolean.TRUE.equals(finaccess)){
                            iniciarCaptura();
                        }else {
                            Toast.makeText(this,
                                    "Se necesita permiso de ubicacion", Toast.LENGTH_SHORT).show();
                        }
                    });

    private void validarYComenzar(){
        trayecto=etTrayecto.getText().toString().trim();
        if(trayecto.isEmpty()){
            etTrayecto.setError("Escribe el nombre del trayecto");
            return;
        }

        if(ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)== PackageManager.PERMISSION_GRANTED){
            iniciarCaptura();
        }else{
            permisosLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void iniciarCaptura(){
        clienteUbicacion.requestLocationUpdates(locationRequest, locationCallBack,
                getMainLooper());
        capturando=true;
        puntosEnviados=0;
        etTrayecto.setEnabled(false);
        btnCaptura.setText("Detener captura");
        tvEstado.setText("Capturando... esperando la primera coordenada");

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void detenerCaptura(){
        clienteUbicacion.removeLocationUpdates(locationCallBack);

        capturando=false;
        etTrayecto.setEnabled(true);
        btnCaptura.setText("Iniciar Captura");
        tvEstado.setText("Captura detenida. Puntos enviados: "+puntosEnviados);

        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void enviarCoordenada(double latitud, double longitud){
        tvUltimaCoordenada.setText(String.format(Locale.US,"Ultima: %.7f, %.7f",latitud,longitud));

        ApiClient.getService()
                .guardarCoordenada(usuario, trayecto, latitud, longitud)
                .enqueue(new Callback<CoordenadaResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<CoordenadaResponse> call,
                                           @NonNull Response<CoordenadaResponse> response) {
                        CoordenadaResponse body = response.body();
                        if (response.isSuccessful()&& body != null && body.isGuardado()){
                            puntosEnviados++;
                            tvEstado.setText("Capturando... puntos enviados: "+puntosEnviados);
                        }else{
                            tvEstado.setText("El servidor respondio con error ("+response.code()+")");
                        }
                    }

                    @Override
                    public void onFailure(Call<CoordenadaResponse> call, Throwable t) {
                        tvEstado.setText("Sin conexion, se reintentara con la siguiente coordenada");
                    }
                });
    }

    @Override
    protected void onDestroy(){
        super.onDestroy();
        if (capturando){
            clienteUbicacion.removeLocationUpdates(locationCallBack);
        }

    }
}